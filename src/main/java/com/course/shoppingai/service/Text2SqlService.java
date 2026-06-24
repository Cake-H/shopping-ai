package com.course.shoppingai.service;

import com.course.shoppingai.model.QueryResponse;
import com.course.shoppingai.mapper.QueryMapper;
import dev.langchain4j.model.chat.ChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 任务四：Text2SQL 智能查询。
 * <p>
 * 默认通过 Langchain4j ChatModel(DeepSeek) + 提示词工程生成 SQL；
 * 当未配置 API Key 或模型调用失败时，自动降级为本地规则模板，保证可用。
 * 所有生成的 SQL 都会经过 {@link #validateSelect} 安全校验后才执行。
 */
@Service
public class Text2SqlService {
    private static final Logger log = LoggerFactory.getLogger(Text2SqlService.class);
    private static final Pattern UNSAFE = Pattern.compile(
            "\\b(insert|update|delete|drop|alter|truncate|merge|create|grant|revoke|call|exec)\\b",
            Pattern.CASE_INSENSITIVE);

    private final QueryMapper queryMapper;
    private final ObjectProvider<ChatModel> chatModelProvider;

    public Text2SqlService(QueryMapper queryMapper, ObjectProvider<ChatModel> chatModelProvider) {
        this.queryMapper = queryMapper;
        this.chatModelProvider = chatModelProvider;
    }

    public QueryResponse ask(String question) {
        String safeQuestion = question == null || question.isBlank() ? "按品类统计销售额" : question;
        String sql = null;
        String source = "规则模板";

        ChatModel chatModel = chatModelProvider.getIfAvailable();
        if (chatModel != null) {
            try {
                sql = askLlm(chatModel, safeQuestion);
                source = "DeepSeek 大模型生成";
            } catch (Exception ex) {
                log.warn("大模型生成 SQL 失败，降级为规则模板：{}", ex.getMessage());
                sql = null;
                source = "规则模板（大模型调用失败后兜底）";
            }
        } else {
            source = "规则模板（未配置 DeepSeek API Key）";
        }

        if (sql == null || sql.isBlank()) {
            sql = fallbackSql(safeQuestion);
        }
        String qLower = safeQuestion.toLowerCase(Locale.ROOT);
        if (isProductQuestion(qLower) && isWorstQuestion(qLower)) {
            sql = bottomProductsSql(extractLimit(safeQuestion, 10));
        }
        validateSelect(sql);

        List<Map<String, Object>> rows = queryMapper.executeSelect(sql);
        List<String> columns = rows.isEmpty() ? List.of() : new ArrayList<>(rows.getFirst().keySet());
        String explanation = buildExplanation(safeQuestion, rows.size());
        return new QueryResponse(safeQuestion, sql, source, columns, rows, explanation);
    }

    /**
     * 基于提示词工程调用大模型生成 SQL：给定 schema、连接键、约束与 few-shot 示例。
     */
    private String askLlm(ChatModel chatModel, String question) {
        String prompt = """
                你是一个 Text2SQL 引擎，目标数据库为 MySQL。只返回一条 SELECT 语句，不要任何解释、不要 markdown 代码块。
                严禁修改数据（不得出现 insert/update/delete/drop 等）。查询末尾不要加分号。列别名用中文。

                数据库表结构：
                customers(customer_id, age, gender, location, subscription_status)
                products(product_id, item_name, category, size, color, price, stock, description)
                purchases(purchase_id, customer_id, product_id, amount, season, review_rating,
                          shipping_type, discount_applied, promo_code_used, previous_purchases,
                          payment_method, frequency_of_purchases)
                orders(order_id, order_no, customer_id, total_amount, status, created_at)
                order_items(item_id, order_id, product_id, quantity, unit_price)

                连接键：
                purchases.customer_id = customers.customer_id
                purchases.product_id = products.product_id

                规则：
                1) 金额单位是美元，字段 amount 即购买金额；评分字段是 review_rating。
                2) 统计时用 round() 保留 2 位小数，count(*) 统计订单数。
                3) "最好/最高/最多"用 desc，"最差/最低/最少"用 asc，通常配合 limit 取若干名。
                4) 列别名给出中文名，例如 as `品类`、as `销售额`（使用反引号包裹中文别名）。
                5) 涉及商品售价时优先用 products.price；历史成交分析用 purchases.amount 汇总。
                6) 需要多表时务必写清 join 条件，避免笛卡尔积。
                7) 问商品「销售额最低/最少/滞销」时，必须从 products LEFT JOIN purchases，销售额用 coalesce(round(sum(o.amount),2),0)，无购买记录的商品计为 0，再按销售额 asc 排序。
                8) 按商品维度统计或列出商品时，SELECT 中必须包含 p.product_id as `商品ID`，便于前端跳转商品详情。

                示例：
                问题：什么商品卖得最好
                SQL：select p.product_id as `商品ID`, p.category as `品类`, p.item_name as `商品`, p.color as `颜色`, p.size as `尺码`, count(o.purchase_id) as `订单数`, round(sum(o.amount), 2) as `销售额`, round(avg(o.review_rating), 2) as `平均评分` from purchases o join products p on o.product_id = p.product_id group by p.product_id, p.item_name, p.category, p.size, p.color order by `销售额` desc limit 10

                示例：
                问题：按品类统计销售额和平均评分，按销售额从高到低
                SQL：select p.category as `品类`, count(*) as `订单数`, round(sum(o.amount), 2) as `销售额`, round(avg(o.review_rating), 2) as `平均评分` from purchases o join products p on o.product_id = p.product_id group by p.category order by `销售额` desc

                问题：哪个季节销售额最高
                SQL：select o.season as `季节`, round(sum(o.amount), 2) as `销售额` from purchases o group by o.season order by `销售额` desc limit 1

                问题：库存低于50的商品有哪些
                SQL：select product_id as `商品ID`, item_name as `商品`, category as `品类`, stock as `库存`, price as `售价` from products where stock < 50 order by stock asc

                问题：销售额最低的5个商品
                SQL：select p.product_id as `商品ID`, p.category as `品类`, p.item_name as `商品`, p.color as `颜色`, p.size as `尺码`, count(o.purchase_id) as `订单数`, coalesce(round(sum(o.amount), 2), 0) as `销售额` from products p left join purchases o on p.product_id = o.product_id group by p.product_id, p.item_name, p.category, p.size, p.color order by coalesce(sum(o.amount), 0) asc limit 5

                问题：%s
                SQL：
                """.formatted(question);
        return cleanSql(chatModel.chat(prompt));
    }

    private String fallbackSql(String question) {
        String q = question.toLowerCase(Locale.ROOT);
        if (containsAny(q, "category", "类别", "品类", "商品类型")) {
            String order = isWorstQuestion(q) ? "3 asc, 2 asc" : "3 desc, 2 desc";
            return """
                    select p.category as "品类", count(*) as "订单数", round(sum(o.amount), 2) as "销售额",
                           round(avg(o.amount), 2) as "平均客单价", round(avg(o.review_rating), 2) as "平均评分"
                    from purchases o join products p on o.product_id = p.product_id
                    group by p.category order by %s
                    """.formatted(order);
        }
        if (isProductQuestion(q) && isWorstQuestion(q) && containsAny(q, "评分", "评价", "review")) {
            return bottomProductsSql(extractLimit(question, 10));
        }
        if (isProductQuestion(q) && isBestQuestion(q) && containsAny(q, "评分", "评价", "review", "口碑")) {
            return topProductsSql("5 desc, 3 desc");
        }
        if (isProductQuestion(q) && isWorstQuestion(q)) {
            return bottomProductsSql(extractLimit(question, 10));
        }
        if (isProductQuestion(q)) {
            return topProductsSql("4 desc, 3 desc");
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

    private String topProductsSql(String order) {
        return """
                select p.product_id as "商品ID", p.category as "品类", p.item_name as "商品", p.color as "颜色", p.size as "尺码",
                       count(o.purchase_id) as "订单数",
                       round(sum(o.amount), 2) as "销售额", round(avg(o.review_rating), 2) as "平均评分"
                from purchases o join products p on o.product_id = p.product_id
                group by p.product_id, p.item_name, p.category, p.size, p.color
                order by %s
                limit 10
                """.formatted(order);
    }

    /** 销售额最低：以 products 为主表左连接，零销售商品销售额计为 0。 */
    private String bottomProductsSql(int limit) {
        return """
                select p.product_id as "商品ID", p.category as "品类", p.item_name as "商品", p.color as "颜色", p.size as "尺码",
                       count(o.purchase_id) as "订单数",
                       coalesce(round(sum(o.amount), 2), 0) as "销售额",
                       coalesce(round(avg(o.review_rating), 2), 0) as "平均评分"
                from products p
                left join purchases o on p.product_id = o.product_id
                group by p.product_id, p.item_name, p.category, p.size, p.color
                order by coalesce(sum(o.amount), 0) asc, count(o.purchase_id) asc
                limit %d
                """.formatted(limit);
    }

    private int extractLimit(String question, int defaultLimit) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d+)\\s*个").matcher(question);
        if (matcher.find()) {
            return Math.min(50, Math.max(1, Integer.parseInt(matcher.group(1))));
        }
        return defaultLimit;
    }

    private String buildExplanation(String question, int rowCount) {
        String q = question.toLowerCase(Locale.ROOT);
        if (rowCount == 0) {
            return "查询执行成功，但没有返回数据。";
        }
        String base = "已根据自然语言问题生成只读查询，并返回 " + rowCount + " 行结果。";
        if (isProductQuestion(q)) {
            base += " 说明：订单数为购买笔数（与商品管理「销量」一致），销售额为成交金额合计（美元）。";
        }
        if (isProductQuestion(q) && isWorstQuestion(q)) {
            base += " 无购买记录的商品销售额计为 0。";
        }
        return base;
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
