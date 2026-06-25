package com.pdfqa.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("AI PDF Question Answering System API")
                .description("REST API for uploading PDFs, semantic search, and chat-based " +
                        "question answering powered by local Ollama models (llama3.2 + nomic-embed-text), " +
                        "with automatic internet-search fallback when the answer is not found in the PDFs.")
                .version("1.0.0")
                .contact(new Contact().name("PDF QA System").email("support@example.com"))
                .license(new License().name("MIT")));
    }
}
