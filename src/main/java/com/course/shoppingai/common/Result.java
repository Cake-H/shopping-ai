package com.course.shoppingai.common;

import java.time.Instant;

/**
 * 统一 API 响应体。
 */
public record Result<T>(
        int code,
        String message,
        T data,
        long timestamp
) {
    public static <T> Result<T> ok(T data) {
        return new Result<>(200, "success", data, Instant.now().toEpochMilli());
    }

    public static <T> Result<T> ok(String message, T data) {
        return new Result<>(200, message, data, Instant.now().toEpochMilli());
    }

    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null, Instant.now().toEpochMilli());
    }

    public static <T> Result<T> fail(String message) {
        return fail(400, message);
    }

    public static <T> Result<T> unauthorized(String message) {
        return fail(401, message);
    }

    public static <T> Result<T> forbidden(String message) {
        return fail(403, message);
    }
}
