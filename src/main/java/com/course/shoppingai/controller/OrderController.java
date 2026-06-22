package com.course.shoppingai.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    @PostMapping
    public Map<String, Object> create(@RequestBody Map<String, Object> payload) {
        return Map.of(
                "success", true,
                "orderNo", "订单" + System.currentTimeMillis(),
                "createdAt", LocalDateTime.now().toString(),
                "message", "模拟购物订单已生成，前端购物流程跑通。"
        );
    }
}
