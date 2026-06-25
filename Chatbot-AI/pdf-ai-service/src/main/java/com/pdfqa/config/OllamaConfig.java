package com.pdfqa.config;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.model.ollama.OllamaEmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Wires LangChain4j's Ollama chat model (llama3.2) and embedding model
 * (nomic-embed-text) as Spring beans, pointed at the local Ollama server.
 *
 * No API keys are required - everything runs against http://localhost:11434.
 */
@Configuration
public class OllamaConfig {

    @Value("${ollama.base-url}")
    private String baseUrl;

    @Value("${ollama.chat-model}")
    private String chatModel;

    @Value("${ollama.embedding-model}")
    private String embeddingModel;

    @Value("${ollama.chat-timeout-seconds:180}")
    private int chatTimeoutSeconds;

    @Value("${ollama.embedding-timeout-seconds:120}")
    private int embeddingTimeoutSeconds;

    @Value("${ollama.temperature:0.1}")
    private double temperature;

    @Bean
    public ChatLanguageModel chatLanguageModel() {
        return OllamaChatModel.builder()
                .baseUrl(baseUrl)
                .modelName(chatModel)
                .temperature(temperature)
                .timeout(Duration.ofSeconds(chatTimeoutSeconds))
                .build();
    }

    @Bean
    public EmbeddingModel embeddingModel() {
        return OllamaEmbeddingModel.builder()
                .baseUrl(baseUrl)
                .modelName(embeddingModel)
                .timeout(Duration.ofSeconds(embeddingTimeoutSeconds))
                .build();
    }
}
