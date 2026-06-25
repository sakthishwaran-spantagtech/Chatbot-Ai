//package com.pdfqa.service;
//
//import com.fasterxml.jackson.databind.JsonNode;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.pdfqa.config.AppProperties;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.jsoup.Jsoup;
//import org.jsoup.nodes.Document;
//import org.jsoup.nodes.Element;
//import org.springframework.http.HttpEntity;
//import org.springframework.http.HttpHeaders;
//import org.springframework.http.HttpMethod;
//import org.springframework.http.MediaType;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//import org.springframework.web.client.RestTemplate;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * Free internet-search fallback used only when the PDF knowledge base does
// * not contain a confident answer. The provider is configurable via
// * {@code app.chat.provider}:
// *
// * <ul>
// *   <li><b>duckduckgo</b> (default) - no API key required, scrapes the public HTML results page.</li>
// *   <li><b>tavily</b> - requires app.chat.tavily-api-key (free tier available).</li>
// *   <li><b>serper</b> - requires app.chat.serper-api-key (free tier available).</li>
// * </ul>
// */
//@Slf4j
//@Service
//@RequiredArgsConstructor
//public class InternetSearchService {
//
//    private final AppProperties appProperties;
//    private final RestTemplate restTemplate = new RestTemplate();
//    private final ObjectMapper objectMapper = new ObjectMapper();
//
//    /**
//     * Runs an internet search and returns a list of "title - snippet (url)" strings
//     * suitable for injecting into an LLM prompt.
//     */
//    public List<String> search(String query) {
//        String provider = appProperties.getChat().getProvider();
//        int maxResults = appProperties.getChat().getInternetSearchMaxResults();
//        try {
////            return switch (provider == null ? "duckduckgo" : provider.toLowerCase()) {
////                case "tavily" -> searchTavily(query, maxResults);
////                case "serper" -> searchSerper(query, maxResults);
////                default -> searchDuckDuckGo(query, maxResults);
////            };
//
//            log.info("Search Provider: {}", provider);
//
//            return switch (provider == null ? "tavily" : provider.toLowerCase()) {
//                case "tavily" -> searchTavily(query, maxResults);
//                case "serper" -> searchSerper(query, maxResults);
//                default -> searchTavily(query, maxResults);
//            };
//
//
//        } catch (Exception e) {
//            log.error("Internet search failed via provider '{}': {}", provider, e.getMessage());
//            return List.of();
//        }
//    }
//
//    /** Free, no-API-key fallback: scrapes DuckDuckGo's HTML-only results endpoint. */
//    private List<String> searchDuckDuckGo(String query, int maxResults) {
//        List<String> results = new ArrayList<>();
//        String url = "https://html.duckduckgo.com/html/?q=" + java.net.URLEncoder.encode(query, java.nio.charset.StandardCharsets.UTF_8);
//
//        Document doc = null;
//        try {
//            doc = Jsoup.connect(url)
//                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
//                    .timeout(8000)
//                    .get();
//        } catch (Exception e) {
//            log.warn("DuckDuckGo search request failed: {}", e.getMessage());
//            return results;
//        }
//
//        for (Element result : doc.select(".result__body")) {
//            if (results.size() >= maxResults) break;
//            String title = result.select(".result__title").text();
//            String snippet = result.select(".result__snippet").text();
//            String link = result.select(".result__url").text();
//            if (!title.isBlank() || !snippet.isBlank()) {
//                results.add(title + " - " + snippet + (link.isBlank() ? "" : " (" + link + ")"));
//            }
//        }
//        log.info("DuckDuckGo fallback search returned {} results for query '{}'", results.size(), query);
//        return results;
//    }
//
//    /** Tavily Search API (https://tavily.com) - requires a free API key. */
//    private List<String> searchTavily(String query, int maxResults) {
//        List<String> results = new ArrayList<>();
//        String apiKey = appProperties.getChat().getTavilyApiKey();
//
//        log.info("Tavily API Key Present: {}",
//                apiKey != null && !apiKey.isBlank());
//
//        if (apiKey == null || apiKey.isBlank()) {
//            log.warn("Tavily provider selected but no API key configured; falling back to DuckDuckGo.");
//            return searchDuckDuckGo(query, maxResults);
//        }
//
//        HttpHeaders headers = new HttpHeaders();
//        headers.setContentType(MediaType.APPLICATION_JSON);
//
////        String body = """
////                {"api_key": "%s", "query": "%s", "max_results": %d}
////                """.formatted(apiKey, query.replace("\"", "\\\""), maxResults);
//
//        String body = """
//         {
//           "api_key": "%s",
//           "query": "%s",
//           "search_depth": "advanced",
//           "max_results": %d
//         }
//          """.formatted(
//                apiKey,
//                query.replace("\"", "\\\""),
//                maxResults
//        );
//
//        ResponseEntity<String> response = restTemplate.exchange(
//                "https://api.tavily.com/search", HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
//
//        try {
//            JsonNode root = objectMapper.readTree(response.getBody());
//            for (JsonNode item : root.path("results")) {
//                String title = item.path("title").asText("");
//                String content = item.path("content").asText("");
//                String resultUrl = item.path("url").asText("");
//                results.add(title + " - " + content + (resultUrl.isBlank() ? "" : " (" + resultUrl + ")"));
//                if (results.size() >= maxResults) break;
//            }
//        } catch (Exception e) {
//            log.error("Failed to parse Tavily response: {}", e.getMessage());
//        }
//        return results;
//    }
//
//    /** Serper.dev Google Search API - requires a free API key. */
//    private List<String> searchSerper(String query, int maxResults) {
//        List<String> results = new ArrayList<>();
//        String apiKey = appProperties.getChat().getSerperApiKey();
//        if (apiKey == null || apiKey.isBlank()) {
//            log.warn("Serper provider selected but no API key configured; falling back to DuckDuckGo.");
//            return searchDuckDuckGo(query, maxResults);
//        }
//
//        HttpHeaders headers = new HttpHeaders();
//        headers.set("X-API-KEY", apiKey);
//        headers.setContentType(MediaType.APPLICATION_JSON);
//
//        String body = """
//                {"q": "%s"}
//                """.formatted(query.replace("\"", "\\\""));
//
//        ResponseEntity<String> response = restTemplate.exchange(
//                "https://google.serper.dev/search", HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
//
//        try {
//            JsonNode root = objectMapper.readTree(response.getBody());
//            for (JsonNode item : root.path("organic")) {
//                String title = item.path("title").asText("");
//                String snippet = item.path("snippet").asText("");
//                String link = item.path("link").asText("");
//                results.add(title + " - " + snippet + (link.isBlank() ? "" : " (" + link + ")"));
//                if (results.size() >= maxResults) break;
//            }
//        } catch (Exception e) {
//            log.error("Failed to parse Serper response: {}", e.getMessage());
//        }
//        return results;
//    }
//}


package com.pdfqa.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pdfqa.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class InternetSearchService {

    private final AppProperties appProperties;
    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<String> search(String query) {

        List<String> results = new ArrayList<>();

        String apiKey = appProperties.getChat().getTavilyApiKey();
        int maxResults = appProperties.getChat().getInternetSearchMaxResults();

        log.info("Searching Tavily for query: {}", query);

        if (apiKey == null || apiKey.isBlank()) {
            log.error("Tavily API key is missing!");
            return results;
        }

        try {

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            String body = """
                    {
                      "api_key": "%s",
                      "query": "%s",
                      "search_depth": "advanced",
                      "max_results": %d
                    }
                    """.formatted(
                    apiKey,
                    query.replace("\"", "\\\""),
                    maxResults
            );

            ResponseEntity<String> response = restTemplate.exchange(
                    "https://api.tavily.com/search",
                    HttpMethod.POST,
                    new HttpEntity<>(body, headers),
                    String.class
            );

            log.info("Tavily Status: {}", response.getStatusCode());

            if(response.getBody() == null){
                log.error("Tavily response body is null");
                return results;
            }

            JsonNode root = objectMapper.readTree(response.getBody());

            JsonNode resultArray = root.path("results");

            for (JsonNode item : resultArray) {

                String title = item.path("title").asText("");
                String content = item.path("content").asText("");
                String url = item.path("url").asText("");

                results.add(
                        title + " - " +
                                content +
                                (url.isBlank() ? "" : " (" + url + ")")
                );
            }

            log.info("Tavily returned {} results", results.size());

        } catch (Exception e) {
            log.error("Tavily search failed: {}", e.getMessage(), e);
        }

        return results;
    }
}