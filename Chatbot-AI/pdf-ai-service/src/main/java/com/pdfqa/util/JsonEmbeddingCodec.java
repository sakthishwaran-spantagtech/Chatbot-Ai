package com.pdfqa.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pdfqa.exception.PdfProcessingException;
import org.springframework.stereotype.Component;

/**
 * Encodes/decodes embedding vectors (float[]) to/from the JSON text format
 * stored in the document_chunks.embedding column.
 */
@Component
public class JsonEmbeddingCodec {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public String encode(float[] vector) {
        try {
            return objectMapper.writeValueAsString(vector);
        } catch (Exception e) {
            throw new PdfProcessingException("Failed to serialize embedding vector: " + e.getMessage(), e);
        }
    }

    public float[] decode(String json) {
        try {
            double[] doubles = objectMapper.readValue(json, double[].class);
            float[] floats = new float[doubles.length];
            for (int i = 0; i < doubles.length; i++) {
                floats[i] = (float) doubles[i];
            }
            return floats;
        } catch (Exception e) {
            throw new PdfProcessingException("Failed to deserialize embedding vector: " + e.getMessage(), e);
        }
    }
}
