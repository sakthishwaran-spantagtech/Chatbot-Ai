package com.pdfqa.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatRequestDto {

    @NotBlank(message = "question must not be blank")
    private String question;

    /** Client-generated id used to group a conversation and provide memory. */
    private String sessionId;

    /** Optional - restrict semantic search to specific document ids. Null/empty = search all. */
    private List<Long> documentIds;
}
