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
public class DocumentDto {
    private Long id;
    private String originalFileName;
    private LocalDateTime uploadDate;
    private Long fileSize;
    private Integer totalChunks;
    private String status;
    private String errorMessage;
}
