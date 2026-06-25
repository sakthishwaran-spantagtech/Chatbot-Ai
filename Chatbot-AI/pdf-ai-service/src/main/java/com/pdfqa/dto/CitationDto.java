package com.pdfqa.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CitationDto {
    private String documentName;
    private Integer chunkIndex;
    private double similarityScore;
    private String snippet;
}
