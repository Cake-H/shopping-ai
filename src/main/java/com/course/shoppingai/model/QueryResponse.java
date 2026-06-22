package com.course.shoppingai.model;

import java.util.List;
import java.util.Map;

public record QueryResponse(
        String question,
        String sql,
        String source,
        List<String> columns,
        List<Map<String, Object>> rows,
        String explanation
) {
}
