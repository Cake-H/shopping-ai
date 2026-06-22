package com.course.shoppingai.service;

import com.course.shoppingai.model.QueryResponse;
import com.course.shoppingai.repository.ShoppingRepository;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class Text2SqlService {
    private static final Pattern UNSAFE = Pattern.compile("\\b(insert|update|delete|drop|alter|truncate|merge|create|grant|revoke)\\b", Pattern.CASE_INSENSITIVE);
    private final ShoppingRepository repository;

    public Text2SqlService(ShoppingRepository repository) {
        this.repository = repository;
    }

    public QueryResponse ask(String question) {
        String source = "规则模板";
        String sql = null;
        String apiKey = System.getenv("OPENAI_API_KEY");
        String useRemoteText2Sql = System.getenv("USE_REMOTE_TEXT2SQL");
        if ("true".equalsIgnoreCase(useRemoteText2Sql) && apiKey != null && !apiKey.isBlank()) {
            try {
                sql = askLlm(question, apiKey);
                source = "大模型生成";
            } catch (Exception ex) {
                sql = null;
                source = "规则模板（大模型调用失败后兜底）";
            }
        }
        if (sql == null || sql.isBlank()) {
            sql = fallbackSql(question);
        }
        validateSelect(sql);
        List<Map<String, Object>> rows = repository.query(sql);
        List<String> columns = rows.isEmpty() ? List.of() : new ArrayList<>(rows.getFirst().keySet());
        String explanation = rows.isEmpty()
                ? "查询执行成功，但没有返回数据。"
                : "已根据自然语言问题生成只读查询，并返回 " + rows.size() + " 行结果。";
        return new QueryResponse(question, sql, source, columns, rows, explanation);
    }

    private String askLlm(String question, String apiKey) {
        ChatModel model = OpenAiChatModel.builder()
                .apiKey(apiKey)
                .modelName(System.getenv().getOrDefault("OPENAI_MODEL", "gpt-4o-mini"))
                .build();
        String prompt = """
                You are a Text2SQL engine for an H2 database. Return only one SELECT statement.
                Never modify data. Never use markdown fences.

                Schema:
                customers(customer_id, age, gender, location, subscription_status)
                products(product_id, item_name, category, size, color)
                purchases(purchase_id, customer_id, product_id, amount, season, review_rating,
                          shipping_type, discount_applied, promo_code_used, previous_purchases,
                          payment_method, frequency_of_purchases)

                Join keys:
                purchases.customer_id = customers.customer_id
                purchases.product_id = products.product_id

                Question: %s
                """.formatted(question);
        return cleanSql(model.chat(prompt));
    }

    private String fallbackSql(String question) {
        String q = question == null ? "" : question.toLowerCase(Locale.ROOT);
        if (containsAny(q, "category", "类别", "品类", "商品类型")) {
            String order;
            if (containsAny(q, "评分", "评价", "review", "口碑")) {
                order = isWorstQuestion(q) ? "5 asc, 2 desc" : "5 desc, 2 desc";
            } else {
                order = isWorstQuestion(q) ? "3 asc, 2 asc" : "3 desc, 2 desc";
            }
            return """
                    select p.category as "品类", count(*) as "订单数", round(sum(o.amount), 2) as "销售额",
                           round(avg(o.amount), 2) as "平均客单价", round(avg(o.review_rating), 2) as "平均评分"
                    from purchases o join products p on o.product_id = p.product_id
                    group by p.category order by %s
                    """.formatted(order);
        }
        if (isProductQuestion(q) && isWorstQuestion(q) && containsAny(q, "评分", "评价", "review")) {
            return """
                    select p.item_name as "商品", p.category as "品类", count(*) as "订单数",
                           round(sum(o.amount), 2) as "销售额", round(avg(o.review_rating), 2) as "平均评分"
                    from purchases o join products p on o.product_id = p.product_id
                    group by p.item_name, p.category
                    order by 5 asc, 3 desc
                    limit 10
                    """;
        }
        if (isProductQuestion(q) && isBestQuestion(q) && containsAny(q, "评分", "评价", "review", "口碑")) {
            return """
                    select p.item_name as "商品", p.category as "品类", count(*) as "订单数",
                           round(sum(o.amount), 2) as "销售额", round(avg(o.review_rating), 2) as "平均评分"
                    from purchases o join products p on o.product_id = p.product_id
                    group by p.item_name, p.category
                    order by 5 desc, 3 desc
                    limit 10
                    """;
        }
        if (isProductQuestion(q) && isWorstQuestion(q)) {
            return """
                    select p.item_name as "商品", p.category as "品类", count(*) as "订单数",
                           round(sum(o.amount), 2) as "销售额", round(avg(o.review_rating), 2) as "平均评分"
                    from purchases o join products p on o.product_id = p.product_id
                    group by p.item_name, p.category
                    order by 4 asc, 3 asc
                    limit 10
                    """;
        }
        if (isProductQuestion(q)) {
            return """
                    select p.item_name as "商品", p.category as "品类", count(*) as "订单数",
                           round(sum(o.amount), 2) as "销售额", round(avg(o.review_rating), 2) as "平均评分"
                    from purchases o join products p on o.product_id = p.product_id
                    group by p.item_name, p.category
                    order by 4 desc, 3 desc
                    limit 10
                    """;
        }
        if (containsAny(q, "season", "季节", "季度")) {
            String order = isWorstQuestion(q) ? "3 asc, 2 asc" : "3 desc, 2 desc";
            return """
                    select o.season as "季节", count(*) as "订单数", round(sum(o.amount), 2) as "销售额",
                           round(avg(o.review_rating), 2) as "平均评分"
                    from purchases o group by o.season order by %s
                    """.formatted(order);
        }
        if (containsAny(q, "gender", "性别", "男性", "女性", "male", "female")) {
            String order = isWorstQuestion(q) ? "3 asc, 2 asc" : "3 desc, 2 desc";
            return """
                    select c.gender as "性别", count(*) as "订单数", round(sum(o.amount), 2) as "销售额",
                           round(avg(o.amount), 2) as "平均客单价"
                    from purchases o join customers c on o.customer_id = c.customer_id
                    group by c.gender order by %s
                    """.formatted(order);
        }
        if (containsAny(q, "payment", "支付", "付款")) {
            String order = isWorstQuestion(q) ? "2 asc, 3 asc" : "2 desc, 3 desc";
            return """
                    select o.payment_method as "支付方式", count(*) as "订单数", round(sum(o.amount), 2) as "销售额"
                    from purchases o group by o.payment_method order by %s
                    """.formatted(order);
        }
        if (containsAny(q, "discount", "折扣", "优惠", "promo")) {
            String order = isWorstQuestion(q) ? "4 asc, 3 asc" : "4 desc, 3 desc";
            return """
                    select o.discount_applied as "是否折扣", o.promo_code_used as "是否使用促销码", count(*) as "订单数",
                           round(sum(o.amount), 2) as "销售额", round(avg(o.amount), 2) as "平均客单价"
                    from purchases o
                    group by o.discount_applied, o.promo_code_used
                    order by %s
                    """.formatted(order);
        }
        if (containsAny(q, "location", "地区", "城市", "州", "地域")) {
            String order = isWorstQuestion(q) ? "3 asc, 2 asc" : "3 desc, 2 desc";
            return """
                    select c.location as "地区", count(*) as "订单数", round(sum(o.amount), 2) as "销售额"
                    from purchases o join customers c on o.customer_id = c.customer_id
                    group by c.location order by %s limit 10
                    """.formatted(order);
        }
        if (containsAny(q, "shipping", "配送", "物流")) {
            String order = isWorstQuestion(q) ? "2 asc, 3 asc" : "2 desc, 3 desc";
            return """
                    select o.shipping_type as "配送方式", count(*) as "订单数", round(sum(o.amount), 2) as "销售额",
                           round(avg(o.review_rating), 2) as "平均评分"
                    from purchases o group by o.shipping_type order by %s
                    """.formatted(order);
        }
        if (containsAny(q, "rating", "评分", "评价", "review")) {
            String order = isWorstQuestion(q) ? "2 asc, 3 desc" : "2 desc, 3 desc";
            return """
                    select p.category as "品类", round(avg(o.review_rating), 2) as "平均评分", count(*) as "订单数"
                    from purchases o join products p on o.product_id = p.product_id
                    group by p.category order by %s
                    """.formatted(order);
        }
        if (containsAny(q, "size", "尺码", "码数", "大小")) {
            String order = isWorstQuestion(q) ? "3 asc, 2 asc" : "3 desc, 2 desc";
            return """
                    select p.size as "尺码", count(*) as "订单数", round(sum(o.amount), 2) as "销售额",
                           round(avg(o.review_rating), 2) as "平均评分"
                    from purchases o join products p on o.product_id = p.product_id
                    group by p.size order by %s
                    """.formatted(order);
        }
        if (containsAny(q, "color", "颜色", "色系")) {
            String order = isWorstQuestion(q) ? "3 asc, 2 asc" : "3 desc, 2 desc";
            return """
                    select p.color as "颜色", count(*) as "订单数", round(sum(o.amount), 2) as "销售额",
                           round(avg(o.review_rating), 2) as "平均评分"
                    from purchases o join products p on o.product_id = p.product_id
                    group by p.color order by %s limit 10
                    """.formatted(order);
        }
        if (containsAny(q, "年龄", "age", "用户年龄", "客群")) {
            String order = isWorstQuestion(q) ? "4 asc, 3 asc" : "4 desc, 3 desc";
            return """
                    select
                        case
                            when c.age < 25 then '25岁以下'
                            when c.age < 35 then '25-34岁'
                            when c.age < 45 then '35-44岁'
                            when c.age < 55 then '45-54岁'
                            else '55岁及以上'
                        end as "年龄段",
                        count(*) as "订单数",
                        round(avg(o.amount), 2) as "平均客单价",
                        round(sum(o.amount), 2) as "销售额"
                    from purchases o join customers c on o.customer_id = c.customer_id
                    group by 1 order by %s
                    """.formatted(order);
        }
        if (containsAny(q, "会员", "订阅", "subscription")) {
            String order = isWorstQuestion(q) ? "3 asc, 2 asc" : "3 desc, 2 desc";
            return """
                    select c.subscription_status as "是否会员", count(*) as "订单数",
                           round(sum(o.amount), 2) as "销售额", round(avg(o.amount), 2) as "平均客单价"
                    from purchases o join customers c on o.customer_id = c.customer_id
                    group by c.subscription_status order by %s
                    """.formatted(order);
        }
        if (containsAny(q, "复购", "购买频率", "frequency")) {
            String order = isWorstQuestion(q) ? "3 asc, 2 asc" : "3 desc, 2 desc";
            return """
                    select o.frequency_of_purchases as "购买频率", count(*) as "订单数",
                           round(sum(o.amount), 2) as "销售额", round(avg(o.previous_purchases), 2) as "平均历史购买次数"
                    from purchases o
                    group by o.frequency_of_purchases order by %s
                    """.formatted(order);
        }
        return """
                select c.customer_id as "客户编号", c.age as "年龄", c.gender as "性别", c.location as "地区",
                       p.item_name as "商品", p.category as "品类",
                       o.amount as "金额", o.season as "季节", o.payment_method as "支付方式", o.review_rating as "评分"
                from purchases o
                join customers c on o.customer_id = c.customer_id
                join products p on o.product_id = p.product_id
                order by o.purchase_id limit 20
                """;
    }

    private void validateSelect(String sql) {
        String normalized = sql == null ? "" : sql.strip().toLowerCase(Locale.ROOT);
        if (!normalized.startsWith("select") || normalized.contains(";") || UNSAFE.matcher(normalized).find()) {
            throw new IllegalArgumentException("只允许执行单条 SELECT 查询。");
        }
    }

    private String cleanSql(String sql) {
        return sql.replace("```sql", "")
                .replace("```", "")
                .strip();
    }

    private boolean containsAny(String value, String... words) {
        for (String word : words) {
            if (value.contains(word)) {
                return true;
            }
        }
        return false;
    }

    private boolean isProductQuestion(String q) {
        return containsAny(q, "商品", "单品", "卖得", "卖的", "销量最高", "销售最好", "最热卖", "爆款", "滞销", "冷门", "item", "product");
    }

    private boolean isBestQuestion(String q) {
        return containsAny(q, "最好", "最高", "最多", "最大", "优秀", "好评", "最热", "爆款", "top", "best");
    }

    private boolean isWorstQuestion(String q) {
        return containsAny(q, "最差", "最低", "最少", "最小", "不好", "不佳", "差评", "滞销", "冷门", "垫底", "worst", "lowest");
    }
}
