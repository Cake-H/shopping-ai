package com.course.shoppingai.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusiness(BusinessException ex) {
        if (ex.getCode() >= 500) {
            log.error("[API-ERR] business | code={} | msg={}", ex.getCode(), ex.getMessage());
        } else {
            log.info("[API-ERR] business | code={} | msg={}", ex.getCode(), ex.getMessage());
        }
        return Result.fail(ex.getCode(), ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("；"));
        log.info("[API-ERR] validation | msg={}", msg);
        return Result.fail(msg);
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleGeneral(Exception ex) {
        log.error("[API-ERR] unhandled | type={} | msg={}", ex.getClass().getSimpleName(), ex.getMessage(), ex);
        return Result.fail(500, ex.getMessage() == null ? "服务器内部错误" : ex.getMessage());
    }
}
