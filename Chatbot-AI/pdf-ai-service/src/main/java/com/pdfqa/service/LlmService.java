package com.pdfqa.service;

import com.pdfqa.dto.ChunkResultDto;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Builds grounded prompts and calls the local Ollama llama3.2 model via
 * LangChain4j. Prompts are deliberately strict to prevent hallucination:
 * the model is instructed to answer ONLY from the supplied context and to
 * emit a specific sentinel token when the context does not contain the answer,
 * so the caller can reliably trigger the internet-search fallback.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LlmService {

    /** Sentinel the model must return verbatim when the PDF context has no answer. */
    public static final String NOT_FOUND_SENTINEL = "NOT_FOUND_IN_PDF";

    private final ChatLanguageModel chatLanguageModel;

    /**
     * Asks the LLM to answer strictly from the provided PDF context chunks.
     * Returns {@link #NOT_FOUND_SENTINEL} (trimmed) if the model determines
     * the context does not contain the answer.
     */
    public String answerFromPdfContext(String question, List<ChunkResultDto> contextChunks, String conversationHistory) {
        StringBuilder context = new StringBuilder();
        for (ChunkResultDto chunk : contextChunks) {
            context.append("[Source: ").append(chunk.getDocumentName())
                    .append(", chunk #").append(chunk.getChunkIndex()).append("]\n")
                    .append(chunk.getChunkText()).append("\n\n");
        }

        String prompt = """
                You are a precise, factual document question-answering assistant.
                Answer the user's question using ONLY the context extracted from the user's uploaded PDF documents below.
                Do not use any outside knowledge. Do not guess. Do not make anything up.

                Rules:
                1. If the context fully or partially answers the question, answer clearly and concisely, citing facts only from the context.
                2. If the context does NOT contain information relevant to the question, respond with EXACTLY this token and nothing else: %s
                3. Never fabricate facts, numbers, names, or citations that are not present in the context.

                %s
                ----- PDF CONTEXT -----
                %s
                ----- END CONTEXT -----

                Question: %s

                Answer:
                """.formatted(
                NOT_FOUND_SENTINEL,
                conversationHistory == null || conversationHistory.isBlank()
                        ? "" : "Previous conversation (for context only, do not treat as source material):\n" + conversationHistory + "\n",
                context.toString().trim(),
                question
        );

        log.debug("Sending PDF-grounded prompt to llama3.2 (context chunks: {})", contextChunks.size());
        String response = chatLanguageModel.generate(prompt);
        return response == null ? "" : response.trim();
    }

    /**
     * Asks the LLM to compose an answer using internet search result snippets,
     * since the PDFs did not contain a confident answer.
     */
    public String answerFromInternetContext(String question, String searchSnippets, String conversationHistory) {
        String prompt = """
                You are a helpful, factual assistant. The user's uploaded PDF documents did not contain
                an answer to this question, so you have been given internet search results instead.

                Answer the question using ONLY the search result snippets below. Be concise and accurate.
                If the snippets are insufficient to answer confidently, say so honestly instead of guessing.

                %s
                ----- INTERNET SEARCH RESULTS -----
                %s
                ----- END SEARCH RESULTS -----

                Question: %s

                Answer:
                """.formatted(
                conversationHistory == null || conversationHistory.isBlank()
                        ? "" : "Previous conversation (for context only):\n" + conversationHistory + "\n",
                searchSnippets,
                question
        );

        log.debug("Sending internet-fallback prompt to llama3.2");
        String response = chatLanguageModel.generate(prompt);
        return response == null ? "" : response.trim();
    }

    public boolean isNotFound(String llmResponse) {
        if (llmResponse == null) return true;
        String trimmed = llmResponse.trim();
        return trimmed.isEmpty()
                || trimmed.equals(NOT_FOUND_SENTINEL)
                || trimmed.contains(NOT_FOUND_SENTINEL);
    }
}
