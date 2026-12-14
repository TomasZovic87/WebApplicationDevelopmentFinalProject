package com.zovic.clublocker.fitting;

import java.util.Map;

/**
 * The outcome of one call to the Fitting Service, so pages never have to catch exceptions.
 *
 *  ok        - the call worked; data holds the response.
 *  offline   - the service could not be reached (down, wrong port, timeout). available = false.
 *  rejected  - the service answered but refused the request (e.g. 400 validation errors).
 *              available = true, error holds the message and fieldErrors the per-field messages.
 */
public record ServiceResult<T>(T data, boolean available, String error, Map<String, String> fieldErrors) {

    public static <T> ServiceResult<T> ok(T data) {
        return new ServiceResult<>(data, true, null, Map.of());
    }

    public static <T> ServiceResult<T> offline(String error) {
        return new ServiceResult<>(null, false, error, Map.of());
    }

    public static <T> ServiceResult<T> rejected(String error, Map<String, String> fieldErrors) {
        return new ServiceResult<>(null, true, error, fieldErrors == null ? Map.of() : fieldErrors);
    }

    public boolean isOk() {
        return available && error == null;
    }

    public boolean isOffline() {
        return !available;
    }
}
