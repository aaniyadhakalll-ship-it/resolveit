package com.resolveit.common.dto;

import java.time.Instant;
import java.util.List;

/**
 * The one JSON shape every error response uses (NFR-6), so the frontend can always show a
 * sensible message. {@code fieldErrors} is only filled for validation failures.
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldError> fieldErrors) {

    public record FieldError(String field, String message) {
    }
}
