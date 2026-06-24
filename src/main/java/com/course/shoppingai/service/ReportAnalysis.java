package com.course.shoppingai.service;

import java.util.List;

/**
 * 智能体生成的多维度结构化分析结果。
 */
public record ReportAnalysis(
        String summary,
        List<String> categoryPositioning,
        List<String> customerPreference,
        List<String> productAffinity,
        List<String> seasonMarketing,
        List<String> paymentConversion,
        List<String> regionInsights,
        List<String> recommendations
) {
}
