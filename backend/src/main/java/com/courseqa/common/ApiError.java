package com.courseqa.common;

import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ApiError(
        Instant timestamp,
        int status,
        String code,
        String message,
        String path,
        List<FieldErrorItem> fieldErrors,
        Map<String, Object> details
) {

    public record FieldErrorItem(String field, String message) {
    }

    public static ApiError of(HttpStatus status, String code, String message, String path) {
        return of(status, code, message, path, List.of(), Map.of());
    }

    public static ApiError of(HttpStatus status, String code, String message, String path,
                              List<FieldErrorItem> fieldErrors, Map<String, Object> details) {
        return new ApiError(
                Instant.now(),
                status.value(),
                code,
                message,
                path,
                fieldErrors == null ? List.of() : fieldErrors,
                details == null ? Map.of() : details
        );
    }
}
