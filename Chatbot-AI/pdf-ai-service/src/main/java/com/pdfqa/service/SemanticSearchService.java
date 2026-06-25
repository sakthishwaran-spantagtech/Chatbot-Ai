package com.pdfqa.service;

import com.pdfqa.config.AppProperties;
import com.pdfqa.dto.ChunkResultDto;
import com.pdfqa.entity.DocumentChunk;
import com.pdfqa.repository.DocumentChunkRepository;
import com.pdfqa.util.CosineSimilarityUtil;
import com.pdfqa.util.JsonEmbeddingCodec;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Performs semantic (vector) search over the uploaded PDF chunks.
 *
 * <p>Embeddings are stored as JSON text in PostgreSQL. This service loads the
 * relevant chunks, computes cosine similarity in Java against the query
 * embedding, and returns the top-K most relevant chunks. For very large
 * corpora, swap this implementation for a pgvector-backed ANN query (see
 * database/schema.sql for the optional pgvector migration).</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SemanticSearchService {

    private final DocumentChunkRepository chunkRepository;
    private final EmbeddingService embeddingService;
    private final JsonEmbeddingCodec embeddingCodec;
    private final AppProperties appProperties;

    @Transactional(readOnly = true)
    public List<ChunkResultDto> search(String question, List<Long> documentIds) {
        List<DocumentChunk> candidates = (documentIds == null || documentIds.isEmpty())
                ? chunkRepository.findAll()
                : chunkRepository.findByDocumentIdIn(documentIds);

        if (candidates.isEmpty()) {
            return List.of();
        }

        float[] queryVector = embeddingService.embed(question);
        int topK = appProperties.getSearch().getTopK();

        return candidates.stream()
                .map(chunk -> {
                    float[] chunkVector = embeddingCodec.decode(chunk.getEmbedding());
                    double score = CosineSimilarityUtil.cosineSimilarity(queryVector, chunkVector);
                    return ChunkResultDto.builder()
                            .chunkId(chunk.getId())
                            .documentId(chunk.getDocument().getId())
                            .documentName(chunk.getDocument().getOriginalFileName())
                            .chunkIndex(chunk.getChunkIndex())
                            .chunkText(chunk.getChunkText())
                            .similarityScore(score)
                            .build();
                })
                .sorted(Comparator.comparingDouble(ChunkResultDto::getSimilarityScore).reversed())
                .limit(topK)
                .collect(Collectors.toList());
    }
}
