package com.course.shoppingai.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;

@Mapper
public interface PurchaseMapper {

    int countByCustomer(@Param("customerId") int customerId);

    int insertPurchase(@Param("customerId") int customerId,
                       @Param("productId") int productId,
                       @Param("amount") BigDecimal amount,
                       @Param("season") String season,
                       @Param("reviewRating") double reviewRating,
                       @Param("shippingType") String shippingType,
                       @Param("discountApplied") String discountApplied,
                       @Param("promoCodeUsed") String promoCodeUsed,
                       @Param("previousPurchases") int previousPurchases,
                       @Param("paymentMethod") String paymentMethod,
                       @Param("frequencyOfPurchases") String frequencyOfPurchases);
}
