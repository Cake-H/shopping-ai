package com.course.shoppingai.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record OrderCreateRequest(
        @NotEmpty(message = "购物车不能为空") List<Item> items
) {
    public record Item(
            @NotNull(message = "商品ID不能为空") Integer productId,
            @NotNull(message = "数量不能为空") @Min(value = 1, message = "数量至少为1") Integer quantity
    ) {}
}
