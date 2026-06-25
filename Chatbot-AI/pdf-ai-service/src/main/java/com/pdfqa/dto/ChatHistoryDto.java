package com.pdfqa.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatHistoryDto {
    private String role;
    private String content;
    private String source;
    private Double similarityScore;
    private LocalDateTime createdAt;
}
