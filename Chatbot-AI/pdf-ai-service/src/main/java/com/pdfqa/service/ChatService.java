package com.pdfqa.service;

import com.pdfqa.config.AppProperties;
import com.pdfqa.dto.*;
import com.pdfqa.entity.ChatMessageEntity;
import com.pdfqa.repository.ChatMessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Orchestrates the hybrid AI search pipeline:
 *
 * <ol>
 *   <li>Embed the question and run semantic search over the uploaded PDF chunks.</li>
 *   <li>If similarity is above the configured threshold, ask llama3.2 to answer strictly
 *       from that PDF context (source = "PDF Document").</li>
 *   <li>If similarity is below threshold, OR the LLM determines the PDF context does not
 *       actually contain the answer, automatically fall back to an internet search and ask
 *       llama3.2 to answer from those results instead (source = "Internet Search").</li>
 * </ol>
 *
 * Every response clearly states its source so the user always knows whether the answer
 * came from their own documents or the web, and conversation history is persisted per
 * session to give the assistant short-term memory.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    public static final String SOURCE_PDF = "PDF Document";
    public static final String SOURCE_INTERNET = "Internet Search";

    private final SemanticSearchService semanticSearchService;
    private final LlmService llmService;
    private final InternetSearchService internetSearchService;
    private final ChatMessageRepository chatMessageRepository;
    private final AppProperties appProperties;

    @Transactional
    public ChatResponseDto ask(ChatRequestDto request) {
        String sessionId = (request.getSessionId() == null || request.getSessionId().isBlank())
                ? UUID.randomUUID().toString()
                : request.getSessionId();

        saveMessage(sessionId, "USER", request.getQuestion(), null, null);

        String history = buildConversationHistory(sessionId);

        List<ChunkResultDto> topChunks = semanticSearchService.search(request.getQuestion(), request.getDocumentIds());
        double maxScore = topChunks.isEmpty() ? 0.0
                : topChunks.get(0).getSimilarityScore();
        double threshold = appProperties.getSearch().getSimilarityThreshold();

        ChatResponseDto response;

        if (!topChunks.isEmpty() && maxScore >= threshold) {
            log.info("Top PDF match score {} >= threshold {} - attempting PDF-grounded answer", maxScore, threshold);
            String pdfAnswer = llmService.answerFromPdfContext(request.getQuestion(), topChunks, history);

            if (!llmService.isNotFound(pdfAnswer)) {
                List<CitationDto> citations = topChunks.stream()
                        .map(c -> CitationDto.builder()
                                .documentName(c.getDocumentName())
                                .chunkIndex(c.getChunkIndex())
                                .similarityScore(round(c.getSimilarityScore()))
                                .snippet(truncate(c.getChunkText(), 220))
                                .build())
                        .collect(Collectors.toList());

                response = ChatResponseDto.builder()
                        .answer(pdfAnswer)
                        .source(SOURCE_PDF)
                        .similarityScore(round(maxScore))
                        .citations(citations)
                        .sessionId(sessionId)
                        .timestamp(LocalDateTime.now())
                        .build();

                saveMessage(sessionId, "ASSISTANT", pdfAnswer, SOURCE_PDF, round(maxScore));
                return response;
            }
            log.info("LLM determined PDF context did not contain the answer - falling back to internet search");
        } else {
            log.info("No PDF match above threshold (best score {}) - falling back to internet search", maxScore);
        }

        response = answerFromInternet(request.getQuestion(), history, sessionId, topChunks.isEmpty() ? 0.0 : maxScore);
        return response;
    }

    private ChatResponseDto answerFromInternet(String question, String history, String sessionId, double bestPdfScore) {
        List<String> snippets = internetSearchService.search(question);

        String answer;
        if (snippets.isEmpty()) {
            answer = "I couldn't find this in your uploaded PDFs, and the internet search did not return any " +
                    "usable results right now. Please try rephrasing the question or check your internet connection.";
        } else {
            String joined = String.join("\n\n", snippets);
            answer = llmService.answerFromInternetContext(question, joined, history);
        }

        ChatResponseDto response = ChatResponseDto.builder()
                .answer(answer)
                .source(SOURCE_INTERNET)
                .similarityScore(round(bestPdfScore))
                .citations(Collections.emptyList())
                .sessionId(sessionId)
                .timestamp(LocalDateTime.now())
                .build();

        saveMessage(sessionId, "ASSISTANT", answer, SOURCE_INTERNET, round(bestPdfScore));
        return response;
    }

    @Transactional(readOnly = true)
    public List<ChatHistoryDto> getHistory(String sessionId) {
        return chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId).stream()
                .map(m -> ChatHistoryDto.builder()
                        .role(m.getRole())
                        .content(m.getContent())
                        .source(m.getSource())
                        .similarityScore(m.getSimilarityScore())
                        .createdAt(m.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    private String buildConversationHistory(String sessionId) {
        List<ChatMessageEntity> recent = chatMessageRepository.findTop10BySessionIdOrderByCreatedAtDesc(sessionId);
        if (recent.isEmpty()) return "";

        int maxMessages = appProperties.getChat().getMaxHistoryMessages();
        List<ChatMessageEntity> ordered = recent.stream()
                .sorted((a, b) -> a.getCreatedAt().compareTo(b.getCreatedAt()))
                .limit(maxMessages)
                .collect(Collectors.toList());

        StringBuilder sb = new StringBuilder();
        for (ChatMessageEntity m : ordered) {
            sb.append(m.getRole()).append(": ").append(m.getContent()).append("\n");
        }
        return sb.toString();
    }

    private void saveMessage(String sessionId, String role, String content, String source, Double score) {
        ChatMessageEntity entity = ChatMessageEntity.builder()
                .sessionId(sessionId)
                .role(role)
                .content(content)
                .source(source)
                .similarityScore(score)
                .createdAt(LocalDateTime.now())
                .build();
        chatMessageRepository.save(entity);
    }

    private double round(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return "";
        return text.length() <= maxLen ? text : text.substring(0, maxLen) + "...";
    }
}
