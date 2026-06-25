//package com.nexahr.ai;
//
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//
//import org.springframework.jdbc.core.JdbcTemplate;
//
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.util.List;
//import java.util.Map;
//
///**
// * Builds a rich database snapshot as context for the Ollama AI.
// * This implements a RAG-style approach: fetch real data first, then let AI synthesize.
// */
//@Service
//@RequiredArgsConstructor
//@Slf4j
//public class DatabaseContextService {
//
//    private final JdbcTemplate jdbcTemplate;
//
//
//    /**
//     * Build complete DB context snapshot for AI prompt injection.
//     */
//    @Transactional(readOnly = true)
//    public String buildDynamicDatabaseContext() {
//
//        log.debug("Building dynamic DB context");
//
//        StringBuilder ctx = new StringBuilder();
//
//        ctx.append("=== LIVE DATABASE CONTEXT ===\n\n");
//
//        List<String> tables = jdbcTemplate.queryForList(
//                """
//                        SELECT table_name
//                        FROM information_schema.tables
//                        WHERE table_schema = 'public'
//                        """,
//                String.class
//        );
//
//        if (tables.isEmpty()) {
//            return "No tables found in database.";
//        }
//
//        for (String table : tables) {
//
//            if (table.equals("flyway_schema_history")) {
//                continue;
//            }
//
//            ctx.append("TABLE NAME: ")
//                    .append(table)
//                    .append("\n");
//
//            try {
//
//                List<Map<String, Object>> rows =
//                        jdbcTemplate.queryForList(
//                                "SELECT * FROM " + table + " LIMIT 10"
//                        );
//
//                if (rows.isEmpty()) {
//
//                    ctx.append("No data found\n");
//
//                } else {
//
//                    for (Map<String, Object> row : rows) {
//
//                        ctx.append(row.toString())
//                                .append("\n");
//                    }
//                }
//
//            } catch (Exception e) {
//
//                ctx.append("Unable to read table\n");
//
//                log.error("Error reading table {}", table, e);
//            }
//
//            ctx.append("\n");
//        }
//
//        ctx.append("=== END DATABASE CONTEXT ===");
//
//        return ctx.toString();
//    }
//
//}