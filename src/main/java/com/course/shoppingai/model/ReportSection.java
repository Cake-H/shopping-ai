package com.course.shoppingai.model;

import java.util.List;

public record ReportSection(
        String title,
        List<String> items
) {}
