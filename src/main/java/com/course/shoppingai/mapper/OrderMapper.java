package com.course.shoppingai.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrderMapper {
    int insertOrder(@Param("orderNo") String orderNo,
                    @Param("customerId") int customerId,
                    @Param("totalAmount") BigDecimal totalAmount);

    Long lastInsertId();

    int insertOrderItem(@Param("orderId") long orderId,
                        @Param("productId") int productId,
                        @Param("quantity") int quantity,
                        @Param("unitPrice") BigDecimal unitPrice);

    List<Map<String, Object>> listOrders(@Param("customerId") Integer customerId,
                                         @Param("offset") int offset,
                                         @Param("limit") int limit);

    long countOrders(@Param("customerId") Integer customerId);

    Map<String, Object> findOrderById(@Param("orderId") long orderId);

    List<Map<String, Object>> findOrderItems(@Param("orderId") long orderId);

    Integer randomCustomerId();

    Integer customerExists(@Param("customerId") int customerId);

    int updateShipInfo(@Param("orderId") long orderId,
                       @Param("status") String status,
                       @Param("carrier") String carrier,
                       @Param("trackingNo") String trackingNo,
                       @Param("shipNote") String shipNote);

    String customerLocation(@Param("customerId") int customerId);
}
