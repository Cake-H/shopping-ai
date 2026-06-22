package com.course.shoppingai.controller;

import com.course.shoppingai.service.AnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final AnalyticsService analyticsService;

    public ProductController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        return analyticsService.products();
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> add(@RequestBody Map<String, String> payload) {
        analyticsService.addProduct(payload);
        return ResponseEntity.ok(Map.of("success", true, "message", "商品已新增"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> update(@PathVariable int id, @RequestBody Map<String, String> payload) {
        analyticsService.updateProduct(id, payload);
        return ResponseEntity.ok(Map.of("success", true, "message", "商品已更新"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable int id) {
        analyticsService.deleteProduct(id);
        return ResponseEntity.ok(Map.of("success", true, "message", "商品已删除"));
    }
}
