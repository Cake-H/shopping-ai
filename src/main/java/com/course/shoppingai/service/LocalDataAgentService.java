package com.course.shoppingai.service;

import com.course.shoppingai.model.QueryResponse;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class LocalDataAgentService {
    private final Text2SqlService text2SqlService;
    private final LocalAiService localAiService;

    public LocalDataAgentService(Text2SqlService text2SqlService, LocalAiService localAiService) {
        this.text2SqlService = text2SqlService;
        this.localAiService = localAiService;
    }

    public Map<String, Object> ask(String question) {
        QueryResponse query = text2SqlService.ask(question);
        String evidence = evidenceText(query);
        String answer;
        String mode = "本地模型结合数据库";
        try {
            answer = localAiService.generate("""
                    你是购物数据分析助手。请只根据“数据库查询结果”回答用户问题。
                    数据库来自本机 CSV 导入，当前问题已先用本地数据检索出证据；这些证据就是你本轮分析的训练材料。
                    不准说自己没有库存或销售能力，不准编造查询结果以外的信息。
                    第一行就是最符合用户问题排序要求的结果：用户问最好就解释第一行为什么最好，用户问最差或最少就解释第一行为什么最差或最少。
                    回答要中文、通俗、简短，并明确引用第一行的关键数字。
                    用户问题：%s
                    数据库查询结果：%s
                    """.formatted(question, evidence), 180);
            if (looksLikeGenericAnswer(answer) || missesTopEvidence(answer, query)) {
                answer = deterministicAnswer(question, query);
                mode = "数据库结果直接回答";
            }
        } catch (Exception ex) {
            answer = deterministicAnswer(question, query);
            mode = "数据库结果直接回答";
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("model", localAiService.modelName());
        result.put("question", question);
        result.put("answer", answer);
        result.put("mode", mode);
        result.put("columns", query.columns());
        result.put("rows", query.rows());
        result.put("querySource", query.source());
        return result;
    }

    private String evidenceText(QueryResponse query) {
        StringBuilder builder = new StringBuilder();
        int limit = Math.min(query.rows().size(), 8);
        for (int i = 0; i < limit; i++) {
            Map<String, Object> row = query.rows().get(i);
            builder.append("第").append(i + 1).append("名：");
            for (String column : query.columns()) {
                builder.append(column).append("=").append(row.get(column)).append("；");
            }
            builder.append("\n");
        }
        return builder.toString();
    }

    private boolean looksLikeGenericAnswer(String answer) {
        if (answer == null || answer.isBlank()) {
            return true;
        }
        return answer.contains("没有实际") || answer.contains("无法") || answer.contains("作为") || answer.contains("请提供")
                || answer.contains("无法直接") || answer.contains("需要更多数据");
    }

    private boolean missesTopEvidence(String answer, QueryResponse query) {
        if (query.rows().isEmpty() || query.columns().isEmpty()) {
            return false;
        }
        Object topValue = query.rows().getFirst().get(query.columns().getFirst());
        return topValue != null && !answer.contains(String.valueOf(topValue));
    }

    private String deterministicAnswer(String question, QueryResponse query) {
        if (query.rows().isEmpty()) {
            return "我已经查询了本地数据库，但没有找到符合条件的数据。";
        }
        Map<String, Object> first = query.rows().getFirst();
        String q = question == null ? "" : question;
        String subjectColumn = query.columns().getFirst();
        Object subject = first.get(subjectColumn);
        String rankText = rankText(q, first);
        String metrics = metricsText(first);
        if (first.containsKey("商品")) {
            subject = first.get("商品");
            return "根据本地数据库统计，" + rankText + "的商品是“" + subject + "”" + metrics
                    + "，依据是查询结果按问题要求排序后的第一行。";
        }
        if (first.containsKey("品类")) {
            subject = first.get("品类");
            return "根据本地数据库统计，" + rankText + "的品类是“" + subject + "”" + metrics
                    + "，依据是查询结果按问题要求排序后的第一行。";
        }
        return "根据本地数据库统计，" + rankText + "的是“" + subject + "”" + metrics
                + "，依据是查询结果按问题要求排序后的第一行。";
    }

    private String rankText(String question, Map<String, Object> first) {
        if (containsAny(question, "评分", "评价", "口碑", "review")) {
            return containsAny(question, "最差", "最低", "不好", "不佳", "差评", "worst", "lowest") ? "评分最低" : "评分最高";
        }
        if (containsAny(question, "销售额", "金额", "收入", "营收")) {
            return containsAny(question, "最差", "最低", "最少", "最小", "不好", "不佳", "滞销", "冷门", "垫底", "worst", "lowest")
                    ? "销售额最低" : "销售额最高";
        }
        if (containsAny(question, "最差", "最低", "最少", "最小", "不好", "不佳", "滞销", "冷门", "垫底", "worst", "lowest")) {
            if (first.containsKey("订单数") && containsAny(question, "订单", "销量", "数量", "最少")) {
                return "订单数最少";
            }
            return "卖得最不好";
        }
        if (containsAny(question, "订单", "销量", "数量", "最多")) {
            return "订单数最多";
        }
        return "卖得最好";
    }

    private String metricsText(Map<String, Object> first) {
        StringBuilder builder = new StringBuilder();
        appendMetric(builder, first, "销售额", "美元");
        appendMetric(builder, first, "订单数", "");
        appendMetric(builder, first, "平均评分", "分");
        appendMetric(builder, first, "平均客单价", "美元");
        appendMetric(builder, first, "平均历史购买次数", "次");
        return builder.isEmpty() ? "" : "，" + builder;
    }

    private void appendMetric(StringBuilder builder, Map<String, Object> row, String column, String unit) {
        if (!row.containsKey(column)) {
            return;
        }
        if (!builder.isEmpty()) {
            builder.append("，");
        }
        builder.append(column).append("为").append(row.get(column)).append(unit);
    }

    private boolean containsAny(String value, String... words) {
        String source = value == null ? "" : value.toLowerCase();
        for (String word : words) {
            if (source.contains(word.toLowerCase())) {
                return true;
            }
        }
        return false;
    }
}
