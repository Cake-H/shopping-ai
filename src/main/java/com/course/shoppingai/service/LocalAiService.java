package com.course.shoppingai.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class LocalAiService {
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();
    private final ObjectMapper objectMapper;
    private final String baseUrl;
    private final String modelName;

    public LocalAiService(
            ObjectMapper objectMapper,
            @Value("${local.ai.base-url:http://localhost:11434}") String baseUrl,
            @Value("${local.ai.model:qwen2.5:0.5b}") String modelName
    ) {
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl;
        this.modelName = modelName;
    }

    public String modelName() {
        return modelName;
    }

    public Map<String, Object> status() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("model", modelName);
        status.put("baseUrl", baseUrl);
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/tags"))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            Map<String, Object> body = objectMapper.readValue(response.body(), new TypeReference<>() {});
            List<Map<String, Object>> models = (List<Map<String, Object>>) body.getOrDefault("models", List.of());
            boolean loaded = models.stream().anyMatch(item -> modelName.equals(String.valueOf(item.get("name"))));
            status.put("available", response.statusCode() == 200 && loaded);
            status.put("message", loaded ? "本地小模型已就绪，可以被网站调用。" : "本地服务已启动，但还没有找到指定模型。");
        } catch (Exception ex) {
            status.put("available", false);
            status.put("message", "本地模型服务不可用，请先启动 Ollama。");
        }
        return status;
    }

    public String generate(String prompt, int maxTokens) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("model", modelName);
            payload.put("prompt", prompt);
            payload.put("stream", false);
            payload.put("options", Map.of(
                    "num_predict", maxTokens,
                    "temperature", 0.2
            ));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/generate"))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("本地模型返回异常状态：" + response.statusCode());
            }
            Map<String, Object> body = objectMapper.readValue(response.body(), new TypeReference<>() {});
            return String.valueOf(body.getOrDefault("response", "")).strip();
        } catch (Exception ex) {
            throw new IllegalStateException("本地模型调用失败：" + ex.getMessage(), ex);
        }
    }
}
