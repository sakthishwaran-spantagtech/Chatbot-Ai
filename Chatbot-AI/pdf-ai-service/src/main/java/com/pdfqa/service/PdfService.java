package com.pdfqa.service;

import com.pdfqa.config.AppProperties;
import com.pdfqa.dto.DocumentDto;
import com.pdfqa.dto.UploadResponseDto;
import com.pdfqa.entity.Document;
import com.pdfqa.entity.DocumentChunk;
import com.pdfqa.entity.DocumentStatus;
import com.pdfqa.exception.InvalidFileException;
import com.pdfqa.exception.PdfProcessingException;
import com.pdfqa.exception.ResourceNotFoundException;
import com.pdfqa.repository.DocumentChunkRepository;
import com.pdfqa.repository.DocumentRepository;
import com.pdfqa.util.JsonEmbeddingCodec;
import com.pdfqa.util.PdfTextExtractor;
import com.pdfqa.util.TextChunker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Handles the full PDF management lifecycle: upload + extraction + chunking +
 * embedding + storage, listing, deletion, and re-indexing.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PdfService {

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final PdfTextExtractor pdfTextExtractor;
    private final TextChunker textChunker;
    private final EmbeddingService embeddingService;
    private final JsonEmbeddingCodec embeddingCodec;
    private final AppProperties appProperties;

    /**
     * Saves the uploaded file to disk, persists Document metadata, then
     * synchronously extracts text, chunks it, generates embeddings via
     * Ollama, and stores everything in PostgreSQL.
     */
    @Transactional
    public UploadResponseDto uploadPdf(MultipartFile file) {
        validate(file);

        String originalFileName = sanitizeFileName(file.getOriginalFilename());
        String storedFileName = UUID.randomUUID() + "_" + originalFileName;

        Path uploadDir = Paths.get(appProperties.getStorage().getUploadDir());
        Path destination = uploadDir.resolve(storedFileName);

        try {
            Files.createDirectories(uploadDir);
            file.transferTo(destination);
        } catch (IOException e) {
            throw new PdfProcessingException("Failed to save uploaded file: " + e.getMessage(), e);
        }

        Document document = Document.builder()
                .fileName(storedFileName)
                .originalFileName(originalFileName)
                .uploadDate(LocalDateTime.now())
                .fileSize(file.getSize())
                .filePath(destination.toString())
                .status(DocumentStatus.PROCESSING)
                .totalChunks(0)
                .build();
        document = documentRepository.save(document);

        try {
            int chunkCount = extractChunkAndEmbed(document, destination.toFile());
            document.setStatus(DocumentStatus.INDEXED);
            document.setTotalChunks(chunkCount);
            documentRepository.save(document);

            log.info("Successfully indexed document id={} ('{}') with {} chunks",
                    document.getId(), originalFileName, chunkCount);

            return UploadResponseDto.builder()
                    .documentId(document.getId())
                    .fileName(originalFileName)
                    .status(document.getStatus().name())
                    .totalChunks(chunkCount)
                    .message("PDF uploaded and indexed successfully.")
                    .build();
        } catch (Exception e) {
            document.setStatus(DocumentStatus.FAILED);
            document.setErrorMessage(e.getMessage());
            documentRepository.save(document);
            log.error("Failed to index document id={}: {}", document.getId(), e.getMessage(), e);
            throw new PdfProcessingException("PDF uploaded but indexing failed: " + e.getMessage(), e);
        }
    }

    private int extractChunkAndEmbed(Document document, File pdfFile) {
        String text = pdfTextExtractor.extractText(pdfFile);
        if (text.isBlank()) {
            throw new PdfProcessingException(
                    "No extractable text was found in this PDF (it may be a scanned/image-only document).");
        }

        List<String> chunks = textChunker.chunk(
                text,
                appProperties.getChunking().getChunkSizeWords(),
                appProperties.getChunking().getChunkOverlapWords());

        if (chunks.isEmpty()) {
            throw new PdfProcessingException("Text extraction succeeded but no chunks could be created.");
        }

        int index = 0;
        for (String chunkText : chunks) {
            float[] vector = embeddingService.embed(chunkText);
            DocumentChunk chunk = DocumentChunk.builder()
                    .document(document)
                    .chunkText(chunkText)
                    .embedding(embeddingCodec.encode(vector))
                    .chunkIndex(index++)
                    .build();
            chunkRepository.save(chunk);
        }
        return chunks.size();
    }

    @Transactional(readOnly = true)
    public List<DocumentDto> listDocuments() {
        return documentRepository.findAllByOrderByUploadDateDesc().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DocumentDto getDocument(Long id) {
        Document document = findOrThrow(id);
        return toDto(document);
    }

    @Transactional
    public void deleteDocument(Long id) {
        Document document = findOrThrow(id);
        try {
            if (document.getFilePath() != null) {
                Files.deleteIfExists(Paths.get(document.getFilePath()));
            }
        } catch (IOException e) {
            log.warn("Could not delete physical file for document id={}: {}", id, e.getMessage());
        }
        documentRepository.delete(document); // cascades to document_chunks
        log.info("Deleted document id={} ('{}')", id, document.getOriginalFileName());
    }

    @Transactional
    public UploadResponseDto reindexDocument(Long id) {
        Document document = findOrThrow(id);
        File file = new File(document.getFilePath());
        if (!file.exists()) {
            throw new PdfProcessingException("Original PDF file is missing on disk; cannot re-index.");
        }

        chunkRepository.deleteByDocumentId(id);
        document.setStatus(DocumentStatus.PROCESSING);
        document.setTotalChunks(0);
        document.setErrorMessage(null);
        documentRepository.save(document);

        try {
            int chunkCount = extractChunkAndEmbed(document, file);
            document.setStatus(DocumentStatus.INDEXED);
            document.setTotalChunks(chunkCount);
            documentRepository.save(document);

            return UploadResponseDto.builder()
                    .documentId(document.getId())
                    .fileName(document.getOriginalFileName())
                    .status(document.getStatus().name())
                    .totalChunks(chunkCount)
                    .message("Document re-indexed successfully.")
                    .build();
        } catch (Exception e) {
            document.setStatus(DocumentStatus.FAILED);
            document.setErrorMessage(e.getMessage());
            documentRepository.save(document);
            throw new PdfProcessingException("Re-indexing failed: " + e.getMessage(), e);
        }
    }

    private Document findOrThrow(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + id));
    }

    private DocumentDto toDto(Document d) {
        return DocumentDto.builder()
                .id(d.getId())
                .originalFileName(d.getOriginalFileName())
                .uploadDate(d.getUploadDate())
                .fileSize(d.getFileSize())
                .totalChunks(d.getTotalChunks())
                .status(d.getStatus().name())
                .errorMessage(d.getErrorMessage())
                .build();
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Uploaded file is empty.");
        }
        String contentType = file.getContentType();
        String name = file.getOriginalFilename();
        boolean isPdf = (contentType != null && contentType.equalsIgnoreCase("application/pdf"))
                || (name != null && name.toLowerCase().endsWith(".pdf"));
        if (!isPdf) {
            throw new InvalidFileException("Only PDF files are supported.");
        }
    }

    private String sanitizeFileName(String name) {
        if (name == null) return "document.pdf";
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
