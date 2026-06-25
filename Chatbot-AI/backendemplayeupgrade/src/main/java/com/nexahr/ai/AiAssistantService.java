package com.nexahr.ai;

import com.nexahr.dto.ChatResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.ai.chat.client.ChatClient;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiAssistantService {

    private final ChatClient chatClient;

//    private final DatabaseContextService contextService;

    private final SchemaReaderService schemaReaderService;

    private final SqlGenerationService sqlGenerationService;

    private final QueryExecutionService queryExecutionService;

    private final AnswerGenerationService answerGenerationService;


    @Transactional(readOnly = true)
    public ChatResponse processQuery(String userMessage) {

        log.info("AI query received: '{}'", userMessage);

        try {

            String schema =
                    schemaReaderService.getDatabaseSchema();

            log.info("Database Schema:\n{}", schema);



            String sql =
                    sqlGenerationService.generateSql(
                            userMessage,
                            schema
                    );

            log.info("Generated SQL: {}", sql);

            var result =
                    queryExecutionService.execute(sql);

            log.info("Query Result: {}", result);

            String answer =
                    answerGenerationService.generateAnswer(
                            userMessage,
                            result
                    );

            return ChatResponse.builder()
                    .answer(answer)
                    .queryType("DATABASE_AI")
                    .dataFound(!result.isEmpty())
                    .source("PostgreSQL")
                    .build();

        } catch (Exception e) {

            log.error("Database AI Error", e);

            return ChatResponse.builder()
                    .answer("Unable to process the query.")
                    .queryType("ERROR")
                    .dataFound(false)
                    .source("DATABASE_AI")
                    .build();
        }
    }


}