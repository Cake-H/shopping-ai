package com.course.shoppingai.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank(message = "商品名称不能为空") String itemName,
        @NotBlank(message = "品类不能为空") String category,
        @NotBlank(message = "尺码不能为空") String size,
        @NotBlank(message = "颜色不能为空") String color,
        @NotNull(message = "售价不能为空") @DecimalMin(value = "0.01", message = "售价必须大于0") BigDecimal price,
        @NotNull(message = "库存不能为空") @Min(value = 0, message = "库存不能为负") Integer stock,
        String description
) {}
