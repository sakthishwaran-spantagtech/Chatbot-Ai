package com.pdfqa.service;

import com.pdfqa.exception.PdfProcessingException;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Generates text embeddings using the local Ollama "nomic-embed-text" model
 * via LangChain4j's EmbeddingModel abstraction.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingService {

    private final EmbeddingModel embeddingModel;

    /**
     * Generates an embedding vector for a single piece of text (a PDF chunk
     * or a user question). Both use the same model, so they live in the same
     * vector space and can be compared directly.
     */
    public float[] embed(String text) {
        try {
            Response<Embedding> response = embeddingModel.embed(TextSegment.from(text));
            return response.content().vector();
        } catch (Exception e) {
            throw new PdfProcessingException(
                    "Failed to generate embedding via Ollama (nomic-embed-text). " +
                            "Make sure Ollama is running locally and the model is pulled: " + e.getMessage(), e);
        }
    }
}
