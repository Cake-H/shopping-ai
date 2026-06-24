package com.course.shoppingai.service;

import com.course.shoppingai.mapper.ProductMapper;
import com.course.shoppingai.model.QueryResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 数据问答智能体：先用 Text2SQL 取出证据结果用于前端展示。
 * 商家端用 QaAgent，用户端用 QaConsumerAgent（隐藏销售额等经营数据）。
 */
@Service
public class LocalDataAgentService {
    private static final Logger log = LoggerFactory.getLogger(LocalDataAgentService.class);
    private static final Set<String> CONSUMER_HIDDEN_COLUMNS = Set.of(
            "销售额", "金额", "平均客单价", "metric_value", "revenue", "avg_order");
    private static final Set<String> INTERNAL_COLUMNS = Set.of("商品ID", "product_id");
    private static final Pattern ANALYSIS_SECTION = Pattern.compile("【简要分析】\\s*([\\s\\S]*)");

    private final Text2SqlService text2SqlService;
    private final ProductMapper productMapper;
    private final ObjectProvider<QaAgent> qaAgentProvider;
    private final ObjectProvider<QaConsumerAgent> qaConsumerAgentProvider;

    public LocalDataAgentService(Text2SqlService text2SqlService,
                                 ProductMapper productMapper,
                                 ObjectProvider<QaAgent> qaAgentProvider,
                                 ObjectProvider<QaConsumerAgent> qaConsumerAgentProvider) {
        this.text2SqlService = text2SqlService;
        this.productMapper = productMapper;
        this.qaAgentProvider = qaAgentProvider;
        this.qaConsumerAgentProvider = qaConsumerAgentProvider;
    }

    public Map<String, Object> ask(String question) {
        return ask(question, false);
    }

    public Map<String, Object> ask(String question, boolean consumer) {
        QueryResponse query = enrichProductIds(text2SqlService.ask(question));
        String answer;
        String mode;
        String model = "DeepSeek 智能体";

        if (consumer) {
            QaConsumerAgent consumerAgent = qaConsumerAgentProvider.getIfAvailable();
            if (consumerAgent != null) {
                try {
                    answer = consumerAgent.answer(question);
                    mode = looksLikeGenericAnswer(answer)
                            ? "数据库结果直接回答（用户端模型回答无效后兜底）"
                            : "DeepSeek 用户端智能体（已售/评分，不含销售额）";
                    if (looksLikeGenericAnswer(answer)) {
                        answer = deterministicAnswer(question, query, true);
                    }
                } catch (Exception ex) {
                    log.warn("QaConsumerAgent 调用失败，降级为确定性回答：{}", ex.getMessage());
                    answer = deterministicAnswer(question, query, true);
                    mode = "数据库结果直接回答（用户端智能体调用失败后兜底）";
                }
            } else {
                answer = deterministicAnswer(question, query, true);
                mode = "数据库结果直接回答（未配置 DeepSeek API Key）";
            }
        } else {
            QaAgent qaAgent = qaAgentProvider.getIfAvailable();
            if (qaAgent != null) {
                try {
                    answer = qaAgent.answer(question);
                    if (looksLikeGenericAnswer(answer)) {
                        answer = deterministicAnswer(question, query, false);
                        mode = "数据库结果直接回答（模型回答无效后兜底）";
                    } else {
                        mode = "DeepSeek 智能体（工具调用 + 自然语言回答）";
                    }
                } catch (Exception ex) {
                    log.warn("QaAgent 调用失败，降级为确定性回答：{}", ex.getMessage());
                    answer = deterministicAnswer(question, query, false);
                    mode = "数据库结果直接回答（智能体调用失败后兜底）";
                }
            } else {
                answer = deterministicAnswer(question, query, false);
                mode = "数据库结果直接回答（未配置 DeepSeek API Key）";
            }
        }

        answer = normalizeAnswer(answer);
        QueryResponse alignQuery = consumer ? toConsumerView(query) : query;
        if (!query.rows().isEmpty()) {
            answer = alignDetailFromQuery(answer, alignQuery, consumer);
            answer = alignConclusionFromQuery(answer, question, alignQuery, consumer);
        }

        QueryResponse viewQuery = alignQuery;
        if (consumer) {
            if (!query.rows().isEmpty()) {
                String llmAnalysis = extractAnalysisSection(answer);
                answer = deterministicAnswer(question, query, true);
                if (!llmAnalysis.isBlank()) {
                    answer = answer.replaceFirst(
                            "【简要分析】[\\s\\S]*",
                            Matcher.quoteReplacement("【简要分析】\n" + stripRevenuePhrases(llmAnalysis)));
                }
            } else {
                answer = stripRevenuePhrases(answer);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("model", model);
        result.put("question", question);
        result.put("answer", answer);
        result.put("mode", mode);
        result.put("consumer", consumer);
        result.put("columns", toDisplayColumns(viewQuery, consumer));
        result.put("rows", viewQuery.rows());
        result.put("querySource", query.source());
        return result;
    }

    private String extractAnalysisSection(String answer) {
        if (answer == null) {
            return "";
        }
        var matcher = ANALYSIS_SECTION.matcher(answer);
        return matcher.find() ? matcher.group(1).strip() : "";
    }

    private QueryResponse toConsumerView(QueryResponse query) {
        List<String> columns = new ArrayList<>();
        for (String column : resolveColumns(query)) {
            if (isHiddenForConsumer(column) || INTERNAL_COLUMNS.contains(column) || "商品ID".equals(column)) {
                continue;
            }
            columns.add("订单数".equals(column) ? "已售" : column);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> row : query.rows()) {
            Map<String, Object> mapped = new LinkedHashMap<>();
            for (String column : columns) {
                String sourceKey = "已售".equals(column) ? "订单数" : column;
                mapped.put(column, row.get(sourceKey));
            }
            copyInternalFields(row, mapped);
            rows.add(mapped);
        }
        return new QueryResponse(query.question(), query.sql(), query.source(), columns, rows, query.explanation());
    }

    private void copyInternalFields(Map<String, Object> source, Map<String, Object> target) {
        for (String key : INTERNAL_COLUMNS) {
            if (source.containsKey(key)) {
                target.put("商品ID", source.get(key));
                return;
            }
        }
        if (source.containsKey("商品ID")) {
            target.put("商品ID", source.get("商品ID"));
        }
    }

    private QueryResponse enrichProductIds(QueryResponse query) {
        if (query.rows().isEmpty()) {
            return query;
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> row : query.rows()) {
            Map<String, Object> enriched = new LinkedHashMap<>(row);
            if (!hasProductId(enriched)) {
                String name = productNameFrom(enriched);
                if (name != null) {
                    Integer id = productMapper.findProductId(
                            name,
                            stringVal(enriched.get("品类")),
                            stringVal(enriched.get("颜色")),
                            stringVal(enriched.get("尺码")));
                    if (id != null) {
                        enriched.put("商品ID", id);
                    }
                }
            }
            rows.add(enriched);
        }
        List<String> columns = new ArrayList<>(resolveColumns(query));
        if (rows.stream().anyMatch(this::hasProductId) && !columns.contains("商品ID")) {
            columns.add(0, "商品ID");
        }
        return new QueryResponse(query.question(), query.sql(), query.source(), columns, rows, query.explanation());
    }

    private boolean hasProductId(Map<String, Object> row) {
        return row.containsKey("商品ID") && row.get("商品ID") != null
                || row.containsKey("product_id") && row.get("product_id") != null;
    }

    private String stringVal(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private List<String> toDisplayColumns(QueryResponse query, boolean consumer) {
        List<String> columns = new ArrayList<>();
        for (String column : resolveColumns(query)) {
            if (INTERNAL_COLUMNS.contains(column) || "商品ID".equals(column)) {
                continue;
            }
            if (consumer && isHiddenForConsumer(column)) {
                continue;
            }
            columns.add(consumer && "订单数".equals(column) ? "已售" : column);
        }
        return columns;
    }

    private List<String> resolveColumns(QueryResponse query) {
        if (!query.columns().isEmpty()) {
            return query.columns();
        }
        if (query.rows().isEmpty()) {
            return List.of();
        }
        return List.copyOf(query.rows().getFirst().keySet());
    }

    private boolean isHiddenForConsumer(String column) {
        if (column == null) {
            return true;
        }
        if (CONSUMER_HIDDEN_COLUMNS.contains(column)) {
            return true;
        }
        String lower = column.toLowerCase();
        return column.contains("销售额") || column.contains("客单价")
                || lower.contains("revenue") || lower.contains("avg_order");
    }

    private String stripRevenuePhrases(String answer) {
        if (answer == null || answer.isBlank()) {
            return answer;
        }
        String s = answer;
        s = s.replaceAll("，?销售额[^，。\\n|]*", "");
        s = s.replaceAll("，?金额[^，。\\n|]*", "");
        s = s.replaceAll("，?平均客单价[^，。\\n|]*", "");
        s = s.replaceAll("，?收入[^，。\\n|]*", "");
        s = s.replaceAll("，?营收[^，。\\n|]*", "");
        s = s.replaceAll("\\|\\s*销售额[^|]*", "");
        s = s.replaceAll("订单数", "已售");
        s = s.replaceAll("(\\d+)笔", "$1件");
        s = s.replaceAll("\\$\\d+(?:\\.\\d+)?", "");
        s = s.replaceAll("\\d+(?:\\.\\d+)?美元", "");
        s = s.replaceAll("，{2,}", "，");
        s = s.replaceAll("，(?=[。\\n])", "");
        s = s.replaceAll("\\|\\s*(?=\\|)", "");
        return s.strip();
    }

    private boolean looksLikeGenericAnswer(String answer) {
        if (answer == null || answer.isBlank()) {
            return true;
        }
        return answer.contains("没有实际") || answer.contains("无法") && answer.contains("提供")
                || answer.contains("请提供") || answer.contains("需要更多数据");
    }

    private String deterministicAnswer(String question, QueryResponse query, boolean consumer) {
        if (query.rows().isEmpty()) {
            return "【结论】\n未查询到符合条件的数据。";
        }
        String q = question == null ? "" : question;
        Map<String, Object> first = consumer ? toConsumerView(query).rows().getFirst() : query.rows().getFirst();
        int limit = Math.min(5, query.rows().size());
        QueryResponse viewQuery = consumer ? toConsumerView(query) : query;
        StringBuilder sb = new StringBuilder();
        sb.append("【结论】\n").append(buildConclusion(q, first, consumer)).append("\n\n");
        sb.append("【数据明细】\n");
        sb.append(buildDetailTable(viewQuery, consumer));
        sb.append("\n\n【简要分析】\n").append(buildBriefAnalysis(q, first, limit, consumer));
        return sb.toString();
    }

    private String buildConclusion(String question, Map<String, Object> first, boolean consumer) {
        String rank = rankText(question, first, consumer);
        String product = productNameFrom(first);
        if (product != null) {
            return rank + "的商品是「" + product + "」" + metricsText(first, consumer) + "。";
        }
        if (first.containsKey("品类")) {
            return rank + "的品类是「" + first.get("品类") + "」" + metricsText(first, consumer) + "。";
        }
        String label = first.values().stream().findFirst().map(String::valueOf).orElse("—");
        return rank + "的是「" + label + "」" + metricsText(first, consumer) + "。";
    }

    private String productNameFrom(Map<String, Object> row) {
        if (row.containsKey("商品")) {
            return String.valueOf(row.get("商品"));
        }
        if (row.containsKey("商品名称")) {
            return String.valueOf(row.get("商品名称"));
        }
        return null;
    }

    /** 用查询首行校正【结论】中的商品/品类名称，避免模型泛化。 */
    private String alignConclusionFromQuery(String answer, String question, QueryResponse query, boolean consumer) {
        if (answer == null || !answer.contains("【结论】") || query.rows().isEmpty()) {
            return answer;
        }
        Map<String, Object> first = query.rows().getFirst();
        if (productNameFrom(first) == null && !first.containsKey("品类")) {
            return answer;
        }
        String conclusion = buildConclusion(question, first, consumer);
        return answer.replaceFirst("【结论】[\\s\\S]*?(?=【数据明细】|$)",
                Matcher.quoteReplacement("【结论】\n" + conclusion + "\n\n"));
    }

    /** 用 Text2SQL 查询结果重建【数据明细】，避免模型泛化商品名或省略列名。 */
    private String alignDetailFromQuery(String answer, QueryResponse query, boolean consumer) {
        if (answer == null || answer.isBlank()) {
            return answer;
        }
        String detail = buildDetailTable(query, consumer);
        if (answer.contains("【数据明细】")) {
            return answer.replaceFirst(
                    "【数据明细】[\\s\\S]*?(?=【简要分析】|$)",
                    Matcher.quoteReplacement("【数据明细】\n" + detail + "\n\n"));
        }
        return answer;
    }

    private String buildDetailTable(QueryResponse query, boolean consumer) {
        List<String> columns = toDisplayColumns(query, consumer);
        if (columns.isEmpty() && !query.rows().isEmpty()) {
            columns = toDisplayColumns(
                    new QueryResponse(query.question(), query.sql(), query.source(),
                            List.copyOf(query.rows().getFirst().keySet()), query.rows(), query.explanation()),
                    consumer);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("表头：").append(String.join(" | ", columns)).append('\n');
        int limit = Math.min(5, query.rows().size());
        for (int i = 0; i < limit; i++) {
            sb.append(formatRankLine(i + 1, columns, query.rows().get(i), consumer));
            if (i < limit - 1) {
                sb.append('\n');
            }
        }
        return sb.toString().strip();
    }

    private String formatRankLine(int index, List<String> columns, Map<String, Object> row, boolean consumer) {
        StringBuilder line = new StringBuilder(rankPrefix(index));
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                line.append(" | ");
            }
            String key = columns.get(i);
            Object value = row.get(key);
            line.append(formatCell(key, value, consumer));
        }
        return line.toString();
    }

    private String formatCell(String key, Object value, boolean consumer) {
        if (value == null) {
            return "—";
        }
        if (consumer) {
            return switch (key) {
                case "已售" -> value + "件";
                default -> String.valueOf(value);
            };
        }
        return switch (key) {
            case "销售额", "金额", "metric_value" -> "$" + value;
            case "订单数" -> value + "笔";
            default -> String.valueOf(value);
        };
    }

    private String buildBriefAnalysis(String question, Map<String, Object> first, int shown, boolean consumer) {
        String product = productNameFrom(first);
        if (consumer) {
            if (product != null && first.containsKey("品类")) {
                return "前 " + shown + " 名中「" + product + "」（" + first.get("品类")
                        + "）人气最高，可作为选购参考。服装品类在热销榜中占比较高。";
            }
            if (first.containsKey("品类")) {
                return "「" + first.get("品类") + "」较受欢迎，选购时可优先考虑。";
            }
            if (product != null) {
                return "「" + product + "」已售领先，可作为选购参考。";
            }
            return "以上展示前 " + shown + " 名查询结果。";
        }
        if (product != null && first.containsKey("品类")) {
            return "前 " + shown + " 名中「" + product + "」（" + first.get("品类")
                    + "）位列第一；各名次为不同具体商品，详见上表。服装品类在热销榜中占比较高，与历史购买数据分布一致。";
        }
        if (first.containsKey("品类")) {
            return "「" + first.get("品类") + "」在当前查询维度中表现领先，建议重点关注该品类运营与备货。";
        }
        if (product != null) {
            return "「" + product + "」位列前茅，可将该商品作为首页推荐或活动主推。";
        }
        return "以上展示前 " + shown + " 名查询结果，完整数据见下方证据表。";
    }

    /** 清洗模型输出：拆行、去 Markdown 残留（保留 emoji）。 */
    private String normalizeAnswer(String answer) {
        if (answer == null || answer.isBlank()) {
            return answer;
        }
        String s = answer.strip();
        s = s.replaceAll("\\*\\*(.+?)\\*\\*", "$1");
        s = s.replaceAll("`([^`]+)`", "$1");
        s = s.replaceAll("：[ \\t]*-[ \\t]", "：\n");
        s = s.replaceAll("[ \\t]+-[ \\t]+(?=第?\\d)", "\n");
        s = s.replaceAll(" ([-•] )", "\n$1");
        s = s.replaceAll(" (?=\\d+\\. )", "\n");
        s = s.replaceAll(" (?=[🥇🥈🥉])", "\n");
        if (!s.contains("【结论】") && !s.contains("【数据明细】")) {
            s = "【结论】\n" + s;
        }
        s = s.replaceAll("\\n{3,}", "\n\n");
        return s.strip();
    }

    private String rankPrefix(int index) {
        return switch (index) {
            case 1 -> "🥇 ";
            case 2 -> "🥈 ";
            case 3 -> "🥉 ";
            default -> index + ". ";
        };
    }

    private String rankText(String question, Map<String, Object> first, boolean consumer) {
        if (containsAny(question, "评分", "评价", "口碑", "review")) {
            return containsAny(question, "最差", "最低", "不好", "不佳", "差评", "worst", "lowest") ? "评分最低" : "评分最高";
        }
        if (consumer) {
            if (containsAny(question, "销售额", "金额", "收入", "营收")) {
                return containsAny(question, "最差", "最低", "最少", "最小", "不好", "不佳", "滞销", "冷门", "垫底", "worst", "lowest")
                        ? "已售最少" : "已售最多";
            }
            if (containsAny(question, "最差", "最低", "最少", "最小", "不好", "不佳", "滞销", "冷门", "垫底", "worst", "lowest")) {
                if (first.containsKey("已售") && containsAny(question, "订单", "销量", "已售", "数量", "最少")) {
                    return "已售最少";
                }
                return "卖得最不好";
            }
            if (containsAny(question, "订单", "销量", "已售", "数量", "最多")) {
                return "已售最多";
            }
            return "卖得最好";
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

    private String metricsText(Map<String, Object> first, boolean consumer) {
        StringBuilder builder = new StringBuilder();
        if (consumer) {
            appendMetric(builder, first, "已售", "件");
            appendMetric(builder, first, "平均评分", "分");
            return builder.isEmpty() ? "" : "，" + builder;
        }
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
