package com.course.shoppingai.controller;

import com.course.shoppingai.common.PageResult;
import com.course.shoppingai.common.RequireRole;
import com.course.shoppingai.common.Result;
import com.course.shoppingai.dto.OrderCreateRequest;
import com.course.shoppingai.dto.OrderPageQuery;
import com.course.shoppingai.dto.ShipOrderRequest;
import com.course.shoppingai.service.OrderService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public Result<Map<String, Object>> create(@Valid @RequestBody OrderCreateRequest request) {
        log.info("调用 OrderService.createOrder，创建订单，itemCount={}",
                request.items() == null ? 0 : request.items().size());
        return Result.ok("下单成功", orderService.createOrder(request));
    }

    @GetMapping
    public Result<PageResult<Map<String, Object>>> list(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        log.info("调用 OrderService.listOrders，分页查询订单，page={}, size={}", page, size);
        return Result.ok(orderService.listOrders(new OrderPageQuery(page, size)));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable long id) {
        log.info("调用 OrderService.orderDetail，查询订单详情，orderId={}", id);
        return Result.ok(orderService.orderDetail(id));
    }

    @PutMapping("/{id}/ship")
    @RequireRole("ADMIN")
    public Result<Map<String, Object>> ship(@PathVariable long id,
                                            @Valid @RequestBody ShipOrderRequest request) {
        log.info("调用 OrderService.shipOrder，订单发货，orderId={}, carrier={}, trackingNo={}",
                id, request.carrier(), request.trackingNo());
        return Result.ok("发货成功", orderService.shipOrder(id, request));
    }
}
