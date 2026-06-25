package com.pdfqa.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponseDto {
    private String answer;
    /** "PDF Document" or "Internet Search" */
    private String source;
    private Double similarityScore;
    private List<CitationDto> citations;
    private String sessionId;
    private LocalDateTime timestamp;
}
