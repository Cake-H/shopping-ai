package com.course.shoppingai.service;

import com.course.shoppingai.repository.ShoppingRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnalyticsService {
    private final ShoppingRepository repository;

    public AnalyticsService(ShoppingRepository repository) {
        this.repository = repository;
    }

    public Map<String, Object> overview() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.putAll(repository.one("""
                select count(*) records,
                       count(distinct c.customer_id) customers,
                       count(distinct p.product_id) products,
                       round(sum(o.amount), 2) revenue,
                       round(avg(o.review_rating), 2) avg_rating
                from purchases o
                join customers c on o.customer_id = c.customer_id
                join products p on o.product_id = p.product_id
                """));
        result.put("topCategory", repository.one("""
                select p.category name, round(sum(o.amount), 2) revenue
                from purchases o join products p on o.product_id = p.product_id
                group by p.category order by revenue desc limit 1
                """));
        result.put("topLocation", repository.one("""
                select c.location name, round(sum(o.amount), 2) revenue
                from purchases o join customers c on o.customer_id = c.customer_id
                group by c.location order by revenue desc limit 1
                """));
        return result;
    }

    public List<Map<String, Object>> categoryRevenue() {
        return repository.query("""
                select p.category label, count(*) orders, round(sum(o.amount), 2) metric_value,
                       round(avg(o.review_rating), 2) rating
                from purchases o join products p on o.product_id = p.product_id
                group by p.category order by metric_value desc
                """);
    }

    public List<Map<String, Object>> seasonRevenue() {
        return repository.query("""
                select o.season label, count(*) orders, round(sum(o.amount), 2) metric_value
                from purchases o group by o.season order by metric_value desc
                """);
    }

    public List<Map<String, Object>> paymentMethod() {
        return repository.query("""
                select o.payment_method label, count(*) orders, round(sum(o.amount), 2) metric_value
                from purchases o group by o.payment_method order by orders desc
                """);
    }

    public List<Map<String, Object>> genderRevenue() {
        return repository.query("""
                select c.gender label, count(*) orders, round(sum(o.amount), 2) metric_value,
                       round(avg(o.amount), 2) avg_order
                from purchases o join customers c on o.customer_id = c.customer_id
                group by c.gender order by metric_value desc
                """);
    }

    public List<Map<String, Object>> products() {
        return repository.query("""
                select p.product_id, p.item_name, p.category, p.size, p.color,
                       count(o.purchase_id) sales,
                       coalesce(round(sum(o.amount), 2), 0) revenue
                from products p
                left join purchases o on p.product_id = o.product_id
                group by p.product_id, p.item_name, p.category, p.size, p.color
                order by revenue desc, p.product_id
                limit 100
                """);
    }

    public void addProduct(Map<String, String> payload) {
        repository.update("""
                insert into products(item_name, category, size, color) values(?, ?, ?, ?)
                """,
                payload.getOrDefault("itemName", "演示商品"),
                payload.getOrDefault("category", "服装"),
                payload.getOrDefault("size", "中码"),
                payload.getOrDefault("color", "黑色"));
    }

    public void updateProduct(int id, Map<String, String> payload) {
        repository.update("""
                update products set item_name=?, category=?, size=?, color=? where product_id=?
                """,
                payload.get("itemName"),
                payload.get("category"),
                payload.get("size"),
                payload.get("color"),
                id);
    }

    public void deleteProduct(int id) {
        Integer used = repository.jdbc().queryForObject("select count(*) from purchases where product_id=?", Integer.class, id);
        if (used != null && used > 0) {
            throw new IllegalArgumentException("该商品已有购买记录，演示系统不允许删除历史引用商品。");
        }
        repository.update("delete from products where product_id=?", id);
    }
}
