package com.course.shoppingai.common;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 从大模型回复中提取 JSON 文本（兼容 Markdown 代码块与前后缀说明文字）。
 */
public final class LlmJsonExtractor {

    private static final Pattern FENCED_JSON = Pattern.compile(
            "```(?:json)?\\s*([\\s\\S]*?)```",
            Pattern.CASE_INSENSITIVE);

    private LlmJsonExtractor() {
    }

    public static String extract(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("模型返回为空，无法解析 JSON");
        }
        String trimmed = text.strip();
        Matcher matcher = FENCED_JSON.matcher(trimmed);
        if (matcher.find()) {
            return matcher.group(1).strip();
        }
        int start = trimmed.indexOf('{');
        int end = trimmed.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1);
        }
        return trimmed;
    }
}
