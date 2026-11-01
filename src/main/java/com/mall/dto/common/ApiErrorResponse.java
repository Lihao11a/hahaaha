package com.mall.dto.common;

import java.util.Map;

public record ApiErrorResponse(
        String code,
        String message,
        Map<String, String> errors
) {
}
