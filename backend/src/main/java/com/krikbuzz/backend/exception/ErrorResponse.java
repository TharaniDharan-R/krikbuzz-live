package com.krikbuzz.backend.exception;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        int status,
        String code,
        String message,
        Instant timestamp,
        Map<String, String> fieldErrors
) {
    public static ErrorResponse of(int status, String code, String message) {
        return new ErrorResponse(status, code, message, Instant.now(), null);
    }

    public static ErrorResponse ofValidation(String message, Map<String, String> fieldErrors) {
        return new ErrorResponse(400, "VALIDATION_ERROR", message, Instant.now(), fieldErrors);
    }
}
