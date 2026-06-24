package com.course.shoppingai.model;

import java.util.List;
import java.util.Map;

public record ReportResponse(
        String title,
        String generatedBy,
        String summary,
        List<String> insights,
        List<ReportSection> sections,
        List<String> recommendations,
        String modelStatus,
        List<String> callSteps,
        List<String> beginnerGuide,
        List<String> actionPlan,
        List<String> followUpQuestions,
        Map<String, Object> metrics
) {
}
