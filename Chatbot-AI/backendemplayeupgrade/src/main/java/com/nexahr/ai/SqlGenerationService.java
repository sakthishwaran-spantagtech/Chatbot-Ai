package com.nexahr.ai;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SqlGenerationService {

    private final ChatClient chatClient;

    public String generateSql(String question,
                              String schema) {

        String prompt = """
            You are PostgreSQL SQL Generator.

            Database Schema:

            %s

            Rules:

            1. Generate only SELECT query
            2. Never generate INSERT
            3. Never generate UPDATE
            4. Never generate DELETE
            5. Never generate DROP
            6. Return SQL only

            Question:
            %s
            """.formatted(schema, question);

        return chatClient.prompt()
                .user(prompt)
                .call()
                .content();
    }
}