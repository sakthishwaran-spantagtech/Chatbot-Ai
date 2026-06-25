package com.pdfqa;

import com.pdfqa.util.CosineSimilarityUtil;
import com.pdfqa.util.TextChunker;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PdfQaApplicationTests {

    @Test
    void cosineSimilarity_identicalVectors_returnsOne() {
        float[] a = {1f, 2f, 3f};
        float[] b = {1f, 2f, 3f};
        assertEquals(1.0, CosineSimilarityUtil.cosineSimilarity(a, b), 0.0001);
    }

    @Test
    void cosineSimilarity_orthogonalVectors_returnsZero() {
        float[] a = {1f, 0f};
        float[] b = {0f, 1f};
        assertEquals(0.0, CosineSimilarityUtil.cosineSimilarity(a, b), 0.0001);
    }

    @Test
    void textChunker_splitsLongTextIntoOverlappingChunks() {
        TextChunker chunker = new TextChunker();
        String text = String.join(" ", java.util.Collections.nCopies(1000, "word"));
        List<String> chunks = chunker.chunk(text, 400, 60);
        assertTrue(chunks.size() > 1);
    }
}
