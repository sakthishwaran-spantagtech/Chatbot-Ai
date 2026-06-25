package com.pdfqa.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Strongly typed binding of the "app.*" configuration tree (chunking, search,
 * storage, chat/internet-search fallback settings).
 */
@Configuration
@ConfigurationProperties(prefix = "app")
@Data
public class AppProperties {

    private final Storage storage = new Storage();
    private final Chunking chunking = new Chunking();
    private final Search search = new Search();
    private final Chat chat = new Chat();

    @Data
    public static class Storage {
        private String uploadDir = "./uploads";
    }

    @Data
    public static class Chunking {
        private int chunkSizeWords = 400;
        private int chunkOverlapWords = 60;
    }

    @Data
    public static class Search {
        private int topK = 5;
        private double similarityThreshold = 0.55;
    }

    @Data
    public static class Chat {
        private int maxHistoryMessages = 10;
        /** duckduckgo | tavily | serper */
        private String provider = "duckduckgo";
        private String tavilyApiKey = "";
        private String serperApiKey = "";
        private int internetSearchMaxResults = 4;
    }
}
