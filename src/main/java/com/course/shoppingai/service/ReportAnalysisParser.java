package com.course.shoppingai.service;

import com.course.shoppingai.common.LlmJsonExtractor;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 将智能体原始文本回复解析为 {@link ReportAnalysis}。
 */
public final class ReportAnalysisParser {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ReportAnalysisParser() {
    }

    public static ReportAnalysis parse(String raw) {
        try {
            String json = LlmJsonExtractor.extract(raw);
            return MAPPER.readValue(json, ReportAnalysis.class);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Failed to parse \"" + abbreviate(raw) + "\" into "
                    + ReportAnalysis.class.getSimpleName(), ex);
        }
    }

    private static String abbreviate(String raw) {
        if (raw == null) {
            return "";
        }
        String oneLine = raw.replace('\n', ' ').strip();
        return oneLine.length() <= 120 ? oneLine : oneLine.substring(0, 120) + "...";
    }
}
