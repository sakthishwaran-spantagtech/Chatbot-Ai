package com.pdfqa.util;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits a large block of text into overlapping chunks suitable for embedding
 * and semantic search. Chunking by word count (with overlap) preserves
 * sentence context across chunk boundaries better than naive character splits.
 */
@Component
public class TextChunker {

    /**
     * @param text          full document text
     * @param chunkSize     target number of words per chunk
     * @param overlap       number of words to overlap between consecutive chunks
     * @return ordered list of text chunks
     */
    public List<String> chunk(String text, int chunkSize, int overlap) {
        List<String> chunks = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return chunks;
        }

        String[] words = text.trim().split("\\s+");
        if (words.length == 0) {
            return chunks;
        }

        int step = Math.max(1, chunkSize - overlap);
        int start = 0;

        while (start < words.length) {
            int end = Math.min(start + chunkSize, words.length);
            StringBuilder sb = new StringBuilder();
            for (int i = start; i < end; i++) {
                sb.append(words[i]);
                if (i < end - 1) sb.append(' ');
            }
            String chunkText = sb.toString().trim();
            if (!chunkText.isEmpty()) {
                chunks.add(chunkText);
            }
            if (end == words.length) {
                break;
            }
            start += step;
        }
        return chunks;
    }
}
