package com.course.shoppingai.dto;

public record LoginResponse(
        String token,
        String username,
        String nickname,
        String role,
        Integer customerId
) {}
