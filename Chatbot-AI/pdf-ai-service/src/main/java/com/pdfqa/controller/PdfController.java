package com.pdfqa.controller;

import com.pdfqa.dto.DocumentDto;
import com.pdfqa.dto.UploadResponseDto;
import com.pdfqa.service.PdfService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/pdf")
@RequiredArgsConstructor
@Tag(name = "PDF Management", description = "Upload, list, delete and re-index PDF documents")
public class PdfController {

    private final PdfService pdfService;

    @PostMapping(value = "/upload", consumes = "multipart/form-data")
    @Operation(summary = "Upload a PDF", description = "Extracts text, splits into chunks, generates embeddings " +
            "via Ollama (nomic-embed-text), and stores everything in PostgreSQL.")
    public ResponseEntity<UploadResponseDto> uploadPdf(@RequestParam("file") MultipartFile file) {
        UploadResponseDto response = pdfService.uploadPdf(file);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/list")
    @Operation(summary = "List uploaded PDFs", description = "Returns metadata for all uploaded documents.")
    public ResponseEntity<List<DocumentDto>> listDocuments() {
        return ResponseEntity.ok(pdfService.listDocuments());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a single document's metadata")
    public ResponseEntity<DocumentDto> getDocument(@PathVariable Long id) {
        return ResponseEntity.ok(pdfService.getDocument(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a PDF", description = "Removes the file from disk and deletes its chunks/embeddings.")
    public ResponseEntity<Void> deleteDocument(@PathVariable Long id) {
        pdfService.deleteDocument(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reindex")
    @Operation(summary = "Re-index a PDF", description = "Re-extracts text and regenerates chunks/embeddings for an existing document.")
    public ResponseEntity<UploadResponseDto> reindexDocument(@PathVariable Long id) {
        return ResponseEntity.ok(pdfService.reindexDocument(id));
    }
}
