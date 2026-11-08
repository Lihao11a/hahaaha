package com.mall.exception;

import com.mall.dto.common.ApiErrorResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.FieldError;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.http.converter.HttpMessageNotReadableException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {


    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);
    // 1. 处理参数校验失败
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException ex) {

        Map<String, String> errors = new LinkedHashMap<>();

        for (FieldError fieldError :
                ex.getBindingResult().getFieldErrors()) {

            String field = fieldError.getField();

            String message = fieldError.getDefaultMessage();

            errors.putIfAbsent(
                    field,
                    message != null ? message : "参数不合法"
            );
        }

        log.warn(
                "订单接口参数校验失败 fields={}",
                errors.keySet()
        );

        ApiErrorResponse response = new ApiErrorResponse(
                "INVALID_PARAMETER",
                "请求参数不合法",
                errors
        );

        return ResponseEntity
                .badRequest()
                .body(response);
    }

    // 2. 处理商品不存在
    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleProductNotFound(
            ProductNotFoundException ex) {

        ApiErrorResponse response = new ApiErrorResponse(
                "PRODUCT_NOT_FOUND",
                "商品不存在",
                Map.of()
        );
        log.warn("商品不存在，code=PRODUCT_NOT_FOUND");
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(response);
    }

    // 3. 处理其他业务异常
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiErrorResponse> handleBusinessException(
            BusinessException ex) {

        ApiErrorResponse response = new ApiErrorResponse(
                "BUSINESS_ERROR",
                "业务请求不符合规则",
                Map.of()
        );

        return ResponseEntity
                .badRequest()
                .body(response);
    }

    // 4. 处理无法解析的 JSON 请求
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidJson(
            HttpMessageNotReadableException ex) {

        ApiErrorResponse response = new ApiErrorResponse(
                "INVALID_JSON",
                "请求JSON格式错误或字段类型不正确",
                Map.of()
        );

        return ResponseEntity
                .badRequest()
                .body(response);
    }
}