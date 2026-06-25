package com.pdfqa.controller;

import com.pdfqa.dto.ChatHistoryDto;
import com.pdfqa.dto.ChatRequestDto;
import com.pdfqa.dto.ChatResponseDto;
import com.pdfqa.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Tag(name = "Chat", description = "Ask questions about uploaded PDFs with automatic internet-search fallback")
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/ask")
    @Operation(summary = "Ask a question", description = "Performs semantic search over uploaded PDFs first; " +
            "if no confident answer is found, automatically falls back to an internet search. The response " +
            "always indicates its source (\"PDF Document\" or \"Internet Search\").")
    public ResponseEntity<ChatResponseDto> ask(@Valid @RequestBody ChatRequestDto request) {
        return ResponseEntity.ok(chatService.ask(request));
    }

    @GetMapping("/history/{sessionId}")
    @Operation(summary = "Get chat history for a session")
    public ResponseEntity<List<ChatHistoryDto>> getHistory(@PathVariable String sessionId) {
        return ResponseEntity.ok(chatService.getHistory(sessionId));
    }
}
