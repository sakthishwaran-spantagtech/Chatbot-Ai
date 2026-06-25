package com.nexahr.ai;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class QueryExecutionService {

    private final JdbcTemplate jdbcTemplate;

    public List<Map<String,Object>> execute(String sql){

        if(!sql.trim().toLowerCase().startsWith("select")){
            throw new RuntimeException("Only SELECT allowed");
        }

        return jdbcTemplate.queryForList(sql);
    }
}