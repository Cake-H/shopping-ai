package com.course.shoppingai.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class ShoppingRepository {
    private final JdbcTemplate jdbcTemplate;

    public ShoppingRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> query(String sql) {
        return jdbcTemplate.queryForList(sql);
    }

    public Map<String, Object> one(String sql) {
        return jdbcTemplate.queryForMap(sql);
    }

    public int update(String sql, Object... args) {
        return jdbcTemplate.update(sql, args);
    }

    public JdbcTemplate jdbc() {
        return jdbcTemplate;
    }
}
