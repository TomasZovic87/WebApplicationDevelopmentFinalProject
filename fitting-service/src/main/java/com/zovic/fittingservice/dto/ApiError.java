package com.zovic.fittingservice.dto;

import java.time.LocalDateTime;
import java.util.Map;

/** JSON body for every error the API returns (400, 404). */
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        Map<String, String> fieldErrors
) {
    public static ApiError of(int status, String error, String message) {
        return new ApiError(LocalDateTime.now(), status, error, message, Map.of());
    }
}
