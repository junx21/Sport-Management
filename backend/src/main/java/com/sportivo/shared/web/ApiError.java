package com.sportivo.shared.web;

import java.time.Instant;
import java.util.Map;

/** Error body returned by every endpoint. */
public record ApiError(Instant timestamp, int status, String code, String message, String path,
                       Map<String, String> fieldErrors) {

    public static ApiError of(int status, String code, String message, String path) {
        return new ApiError(Instant.now(), status, code, message, path, null);
    }
}
