package com.course.shoppingai.dto;

import jakarta.validation.constraints.NotBlank;

public record ShipOrderRequest(
        @NotBlank(message = "物流公司不能为空") String carrier,
        @NotBlank(message = "运单号不能为空") String trackingNo,
        String shipNote
) {}
