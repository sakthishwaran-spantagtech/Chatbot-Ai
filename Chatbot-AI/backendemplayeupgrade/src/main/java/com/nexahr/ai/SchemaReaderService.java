package com.nexahr.ai;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class SchemaReaderService {

    private final JdbcTemplate jdbcTemplate;

    public String getDatabaseSchema() {

        StringBuilder schema = new StringBuilder();

        List<String> tables = jdbcTemplate.queryForList(
                """
                SELECT table_name
                FROM information_schema.tables
                WHERE table_schema='public'
                ORDER BY table_name
                """,
                String.class
        );

        log.info("Tables Found: {}", tables);

        for (String table : tables) {

            schema.append("TABLE: ").append(table).append("\n");

            List<String> columns = jdbcTemplate.queryForList(
                    """
                    SELECT column_name
                    FROM information_schema.columns
                    WHERE table_schema='public'
                    AND table_name=?
                    ORDER BY ordinal_position
                    """,
                    String.class,
                    table
            );

            schema.append("COLUMNS: ")
                    .append(String.join(", ", columns))
                    .append("\n\n");
        }

        String dbName =
                jdbcTemplate.queryForObject(
                        "SELECT current_database()",
                        String.class
                );

        log.info("CONNECTED DB = {}", dbName);
        log.info("Generated Schema:\n{}", schema);

        return schema.toString();
    }
}