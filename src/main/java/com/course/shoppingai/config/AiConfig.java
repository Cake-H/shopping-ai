package com.course.shoppingai.config;

import com.course.shoppingai.service.AnalyticsAgent;
import com.course.shoppingai.service.AnalyticsTools;
import com.course.shoppingai.service.QaAgent;
import com.course.shoppingai.service.QaConsumerAgent;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * 大模型与智能体装配。
 * <p>
 * 仅当 deepseek.api-key 配置了非空值时，才创建 ChatModel 与两个 AiServices Agent；
 * 未配置时这些 Bean 不存在，业务层会自动降级为本地规则模式，系统仍可启动与运行。
 * <p>
 * DeepSeek 提供 OpenAI 兼容接口，因此直接复用 langchain4j-open-ai 的 OpenAiChatModel。
 */
@Configuration
public class AiConfig {
    private static final Logger log = LoggerFactory.getLogger(AiConfig.class);

    @Bean
    @ConditionalOnExpression("!'${deepseek.api-key:}'.isEmpty() and !'${deepseek.api-key:}'.startsWith('在此')")
    public ChatModel chatModel(
            @Value("${deepseek.api-key}") String apiKey,
            @Value("${deepseek.base-url:https://api.deepseek.com/v1}") String baseUrl,
            @Value("${deepseek.model:deepseek-chat}") String modelName,
            @Value("${deepseek.temperature:0.2}") double temperature,
            @Value("${deepseek.timeout-seconds:60}") long timeoutSeconds) {
        log.info("启用 DeepSeek 大模型：baseUrl={}, model={}, 将通过 Langchain4j 调用。", baseUrl, modelName);
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(modelName)
                .temperature(temperature)
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .build();
    }

    @Bean
    @ConditionalOnBean(ChatModel.class)
    public AnalyticsAgent analyticsAgent(ChatModel chatModel, AnalyticsTools analyticsTools) {
        log.info("装配智能分析报告 Agent（AiServices + @Tool）。");
        return AiServices.builder(AnalyticsAgent.class)
                .chatModel(chatModel)
                .tools(analyticsTools)
                .build();
    }

    @Bean
    @ConditionalOnBean(ChatModel.class)
    public QaAgent qaAgent(ChatModel chatModel, AnalyticsTools analyticsTools) {
        log.info("装配商家端数据问答 Agent（AiServices + @Tool）。");
        return AiServices.builder(QaAgent.class)
                .chatModel(chatModel)
                .tools(analyticsTools)
                .build();
    }

    @Bean
    @ConditionalOnBean(ChatModel.class)
    public QaConsumerAgent qaConsumerAgent(ChatModel chatModel, AnalyticsTools analyticsTools) {
        log.info("装配用户端数据问答 Agent（AiServices + @Tool，隐藏经营数据）。");
        return AiServices.builder(QaConsumerAgent.class)
                .chatModel(chatModel)
                .tools(analyticsTools)
                .build();
    }
}
