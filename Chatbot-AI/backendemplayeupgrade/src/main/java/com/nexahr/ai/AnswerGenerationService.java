package com.nexahr.ai;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AnswerGenerationService {

    private final ChatClient chatClient;

    public String generateAnswer(String question,
                                 Object result){

        String prompt = """
You are a database assistant.

Convert database results into a direct human answer.

RULES:
1. Never explain JSON.
2. Never explain arrays.
3. Never explain key-value pairs.
4. Give only the final answer.
5. Maximum 1 sentence.
6. If result is empty, say:
   No data found in database.

Question:
%s

Database Result:
%s
""".formatted(question, result);

        return chatClient.prompt()
                .user(prompt)
                .call()
                .content();
    }
}