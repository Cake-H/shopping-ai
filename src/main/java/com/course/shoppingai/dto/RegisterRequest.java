package com.course.shoppingai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "账号不能为空") String username,
        @NotBlank(message = "密码不能为空") @Size(min = 6, message = "密码至少六位") String password,
        String nickname
) {}
