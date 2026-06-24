package com.course.shoppingai.service;

import com.course.shoppingai.common.BusinessException;
import com.course.shoppingai.common.PageResult;
import com.course.shoppingai.dto.OrderCreateRequest;
import com.course.shoppingai.dto.OrderPageQuery;
import com.course.shoppingai.dto.ShipOrderRequest;
import com.course.shoppingai.entity.Product;
import com.course.shoppingai.mapper.OrderMapper;
import com.course.shoppingai.mapper.ProductMapper;
import com.course.shoppingai.mapper.PurchaseMapper;
import com.course.shoppingai.security.UserContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private final OrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final PurchaseMapper purchaseMapper;

    public OrderService(OrderMapper orderMapper, ProductMapper productMapper, PurchaseMapper purchaseMapper) {
        this.orderMapper = orderMapper;
        this.productMapper = productMapper;
        this.purchaseMapper = purchaseMapper;
    }

    @Transactional
    public Map<String, Object> createOrder(OrderCreateRequest request) {
        int customerId = resolveCustomer();
        String customerName = orderMapper.customerLocation(customerId);

        BigDecimal total = BigDecimal.ZERO;
        for (var item : request.items()) {
            Product product = productMapper.findById(item.productId());
            if (product == null) {
                throw new BusinessException("商品不存在：" + item.productId());
            }
            if (product.getStock() < item.quantity()) {
                throw new BusinessException("商品「" + product.getItemName() + "」库存不足");
            }
            BigDecimal unitPrice = resolveUnitPrice(product);
            total = total.add(unitPrice.multiply(BigDecimal.valueOf(item.quantity())));
        }

        String orderNo = "SO" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"));
        orderMapper.insertOrder(orderNo, customerId, total);
        long orderId = orderMapper.lastInsertId();

        int itemCount = 0;
        int previousPurchases = purchaseMapper.countByCustomer(customerId);
        String season = currentSeason();
        for (var item : request.items()) {
            Product product = productMapper.findById(item.productId());
            BigDecimal unitPrice = resolveUnitPrice(product);
            int updated = productMapper.decreaseStock(item.productId(), item.quantity());
            if (updated == 0) {
                throw new BusinessException("扣减库存失败，请重试");
            }
            orderMapper.insertOrderItem(orderId, item.productId(), item.quantity(), unitPrice);
            for (int i = 0; i < item.quantity(); i++) {
                purchaseMapper.insertPurchase(
                        customerId,
                        item.productId(),
                        unitPrice,
                        season,
                        4.0,
                        "标准配送",
                        "否",
                        "否",
                        previousPurchases,
                        "在线支付",
                        "每月");
                previousPurchases++;
            }
            itemCount += item.quantity();
        }

        log.info("订单创建：orderNo={}, customerId={}, amount={}", orderNo, customerId, total);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderId", orderId);
        result.put("orderNo", orderNo);
        result.put("customerId", customerId);
        result.put("customerName", customerName);
        result.put("totalAmount", total);
        result.put("itemCount", itemCount);
        result.put("createdAt", LocalDateTime.now().toString());
        result.put("message", "下单成功");
        return result;
    }

    public PageResult<Map<String, Object>> listOrders(OrderPageQuery query) {
        int page = PageResult.normalizePage(query.page());
        int size = PageResult.normalizeSize(query.size(), 10, 50);
        Integer customerId = UserContext.isAdmin() ? null : UserContext.get().getCustomerId();
        long total = orderMapper.countOrders(customerId);
        List<Map<String, Object>> records = orderMapper.listOrders(
                customerId, PageResult.offset(page, size), size);
        return new PageResult<>(records, total, page, size);
    }

    public Map<String, Object> orderDetail(long orderId) {
        Map<String, Object> order = orderMapper.findOrderById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!UserContext.isAdmin()) {
            Integer customerId = UserContext.get().getCustomerId();
            Object orderCustomer = order.get("customer_id");
            if (customerId == null || !customerId.equals(((Number) orderCustomer).intValue())) {
                throw new BusinessException(403, "无权查看该订单");
            }
        }
        order.put("items", orderMapper.findOrderItems(orderId));
        return order;
    }

    public Map<String, Object> shipOrder(long orderId, ShipOrderRequest request) {
        Map<String, Object> order = orderMapper.findOrderById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        String status = String.valueOf(order.get("status"));
        if ("已发货".equals(status) || "已完成".equals(status)) {
            throw new BusinessException("订单已发货，请勿重复操作");
        }
        orderMapper.updateShipInfo(orderId, "已发货",
                request.carrier().trim(),
                request.trackingNo().trim(),
                request.shipNote() == null ? "" : request.shipNote().trim());
        return orderDetail(orderId);
    }

    private int resolveCustomer() {
        var user = UserContext.get();
        if (user.getCustomerId() != null && orderMapper.customerExists(user.getCustomerId()) > 0) {
            return user.getCustomerId();
        }
        return orderMapper.randomCustomerId();
    }

    private BigDecimal resolveUnitPrice(Product product) {
        if (product.getPrice() != null && product.getPrice().compareTo(BigDecimal.ZERO) > 0) {
            return product.getPrice();
        }
        Double avg = productMapper.avgPurchasePrice(product.getProductId());
        if (avg != null && avg > 0) {
            return BigDecimal.valueOf(avg);
        }
        return BigDecimal.valueOf(59.0);
    }

    private String currentSeason() {
        int month = LocalDateTime.now().getMonthValue();
        if (month >= 3 && month <= 5) {
            return "春季";
        }
        if (month >= 6 && month <= 8) {
            return "夏季";
        }
        if (month >= 9 && month <= 11) {
            return "秋季";
        }
        return "冬季";
    }
}
