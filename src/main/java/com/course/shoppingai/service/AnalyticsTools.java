package com.course.shoppingai.service;

import com.course.shoppingai.repository.ShoppingRepository;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 智能体可调用的工具集（Langchain4j @Tool）。
 * <p>
 * 每个工具方法都直接查询 MySQL 数据库，并把真实统计结果格式化为中文文本返回给大模型。
 * 模型在生成分析报告或回答用户问题时，会自主决定调用哪些工具、以什么顺序调用，
 * 这正是 Langchain4j AiServices + Function Calling 的“智能体”工作方式。
 * <p>
 * 所有数字均来自数据库实时查询，不存在硬编码或编造。
 */
@Component
public class AnalyticsTools {

    private final ShoppingRepository repository;

    public AnalyticsTools(ShoppingRepository repository) {
        this.repository = repository;
    }

    @Tool("获取整体经营概览：总购买记录数、客户数、商品数、总销售额（美元）、平均评分")
    public String overview() {
        Map<String, Object> row = repository.one("""
                select count(*) records,
                       count(distinct o.customer_id) customers,
                       count(distinct o.product_id) products,
                       round(sum(o.amount), 2) revenue,
                       round(avg(o.review_rating), 2) avg_rating
                from purchases o
                """);
        return "整体概览：购买记录 %s 条，客户 %s 人，商品 %s 个，总销售额 %s 美元，平均评分 %s。"
                .formatted(row.get("records"), row.get("customers"), row.get("products"),
                        row.get("revenue"), row.get("avg_rating"));
    }

    @Tool("按品类统计订单数、销售额（美元）和平均评分，按销售额从高到低排列")
    public String categoryStats() {
        return formatRows("品类", repository.query("""
                select p.category label, count(*) orders, round(sum(o.amount), 2) revenue,
                       round(avg(o.review_rating), 2) avg_rating
                from purchases o join products p on o.product_id = p.product_id
                group by p.category order by revenue desc
                """), "品类", "orders", "revenue", "avg_rating");
    }

    @Tool("按季节统计订单数和销售额（美元），按销售额从高到低排列")
    public String seasonStats() {
        return formatRows("季节", repository.query("""
                select o.season label, count(*) orders, round(sum(o.amount), 2) revenue
                from purchases o group by o.season order by revenue desc
                """), "季节", "orders", "revenue");
    }

    @Tool("按支付方式统计订单数和销售额（美元），按订单数从高到低排列")
    public String paymentStats() {
        return formatRows("支付方式", repository.query("""
                select o.payment_method label, count(*) orders, round(sum(o.amount), 2) revenue
                from purchases o group by o.payment_method order by orders desc
                """), "支付方式", "orders", "revenue");
    }

    @Tool("按客户性别统计订单数、销售额（美元）和平均客单价（美元）")
    public String genderStats() {
        return formatRows("性别", repository.query("""
                select c.gender label, count(*) orders, round(sum(o.amount), 2) revenue,
                       round(avg(o.amount), 2) avg_order
                from purchases o join customers c on o.customer_id = c.customer_id
                group by c.gender order by revenue desc
                """), "性别", "orders", "revenue", "avg_order");
    }

    @Tool("按地区统计订单数和销售额（美元），返回销售额最高的前 topN 个地区")
    public String locationStats(int topN) {
        int limit = Math.max(1, Math.min(topN, 50));
        return formatRows("地区", repository.query("""
                select c.location label, count(*) orders, round(sum(o.amount), 2) revenue
                from purchases o join customers c on o.customer_id = c.customer_id
                group by c.location order by revenue desc limit %d
                """.formatted(limit)), "地区", "orders", "revenue");
    }

    @Tool("按商品统计订单数、销售额（美元）和平均评分。direction=top 表示销售额最高，direction=bottom 表示销售额最低（含零销售商品）。返回前 topN 个")
    public String productStats(String direction, int topN) {
        int limit = Math.max(1, Math.min(topN, 50));
        if ("bottom".equalsIgnoreCase(direction)) {
            return formatRows("商品", repository.query("""
                    select p.category category, p.item_name label, p.color color, p.size size,
                           count(o.purchase_id) orders,
                           coalesce(round(sum(o.amount), 2), 0) revenue,
                           coalesce(round(avg(o.review_rating), 2), 0) avg_rating
                    from products p
                    left join purchases o on p.product_id = o.product_id
                    group by p.product_id, p.item_name, p.category, p.size, p.color
                    order by coalesce(sum(o.amount), 0) asc, count(o.purchase_id) asc
                    limit %d
                    """.formatted(limit)), "category", "label", "color", "size", "orders", "revenue", "avg_rating");
        }
        return formatRows("商品", repository.query("""
                select p.category category, p.item_name label, p.color color, p.size size,
                       count(o.purchase_id) orders,
                       round(sum(o.amount), 2) revenue, round(avg(o.review_rating), 2) avg_rating
                from purchases o join products p on o.product_id = p.product_id
                group by p.product_id, p.item_name, p.category, p.size, p.color
                order by revenue desc limit %d
                """.formatted(limit)), "category", "label", "color", "size", "orders", "revenue", "avg_rating");
    }

    @Tool("按年龄段（25岁以下/25-34/35-44/45-54/55及以上）统计订单数、平均客单价和销售额（美元）")
    public String ageStats() {
        return formatRows("年龄段", repository.query("""
                select case
                            when c.age < 25 then '25岁以下'
                            when c.age < 35 then '25-34岁'
                            when c.age < 45 then '35-44岁'
                            when c.age < 55 then '45-54岁'
                            else '55岁及以上' end label,
                       count(*) orders, round(avg(o.amount), 2) avg_order,
                       round(sum(o.amount), 2) revenue
                from purchases o join customers c on o.customer_id = c.customer_id
                group by 1 order by revenue desc
                """), "年龄段", "orders", "avg_order", "revenue");
    }

    @Tool("按是否订阅会员统计订单数、销售额（美元）和平均客单价（美元）")
    public String subscriptionStats() {
        return formatRows("是否会员", repository.query("""
                select c.subscription_status label, count(*) orders,
                       round(sum(o.amount), 2) revenue, round(avg(o.amount), 2) avg_order
                from purchases o join customers c on o.customer_id = c.customer_id
                group by c.subscription_status order by revenue desc
                """), "是否会员", "orders", "revenue", "avg_order");
    }

    @Tool("按配送方式统计订单数、销售额（美元）和平均评分")
    public String shippingStats() {
        return formatRows("配送方式", repository.query("""
                select o.shipping_type label, count(*) orders, round(sum(o.amount), 2) revenue,
                       round(avg(o.review_rating), 2) avg_rating
                from purchases o group by o.shipping_type order by revenue desc
                """), "配送方式", "orders", "revenue", "avg_rating");
    }

    @Tool("按购买频率统计订单数、销售额（美元）和平均历史购买次数")
    public String frequencyStats() {
        return formatRows("购买频率", repository.query("""
                select o.frequency_of_purchases label, count(*) orders,
                       round(sum(o.amount), 2) revenue, round(avg(o.previous_purchases), 2) avg_previous
                from purchases o group by o.frequency_of_purchases order by revenue desc
                """), "购买频率", "orders", "revenue", "avg_previous");
    }

    @Tool("按品类统计平均评分和订单数，用于识别口碑最好/最差的品类")
    public String ratingStats() {
        return formatRows("品类", repository.query("""
                select p.category label, round(avg(o.review_rating), 2) avg_rating, count(*) orders
                from purchases o join products p on o.product_id = p.product_id
                group by p.category order by avg_rating desc
                """), "品类", "avg_rating", "orders");
    }

    private String formatRows(String dimensionName, List<Map<String, Object>> rows, String... columns) {
        if (rows.isEmpty()) {
            return "暂无" + dimensionName + "统计数据。";
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = rows.get(i);
            builder.append("第").append(i + 1).append("名：");
            for (String column : columns) {
                Object value = row.get(column);
                builder.append(translateColumn(column)).append("=").append(value).append("，");
            }
            builder.append("\n");
        }
        return builder.toString().strip();
    }

    private String translateColumn(String column) {
        return switch (column) {
            case "label" -> "商品";
            case "orders" -> "订单数";
            case "revenue" -> "销售额(美元)";
            case "avg_rating" -> "平均评分";
            case "avg_order" -> "平均客单价(美元)";
            case "avg_previous" -> "平均历史购买次数";
            case "category" -> "品类";
            case "size" -> "尺码";
            case "color" -> "颜色";
            default -> column;
        };
    }
}
