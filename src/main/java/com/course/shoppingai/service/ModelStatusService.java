package com.course.shoppingai.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 大模型状态服务：报告 DeepSeek 配置情况，供前端“模型状态”展示与答辩说明使用。
 */
@Service
public class ModelStatusService {

    private final String apiKey;
    private final String baseUrl;
    private final String modelName;

    public ModelStatusService(
            @Value("${deepseek.api-key:}") String apiKey,
            @Value("${deepseek.base-url:https://api.deepseek.com/v1}") String baseUrl,
            @Value("${deepseek.model:deepseek-chat}") String modelName) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.baseUrl = baseUrl;
        this.modelName = modelName;
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty() && !apiKey.startsWith("在此");
    }

    public Map<String, Object> status() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("model", modelName);
        status.put("baseUrl", baseUrl);
        status.put("available", isConfigured());
        status.put("message", isConfigured()
                ? "DeepSeek 大模型已配置，智能体将通过 Langchain4j 调用真实模型。"
                : "未配置 DeepSeek API Key，当前为本地规则模式；配置后 Text2SQL 与智能报告将自动启用大模型。");
        return status;
    }
}
