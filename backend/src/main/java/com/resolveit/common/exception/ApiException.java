package com.resolveit.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Base class for errors we throw on purpose. Each subclass maps to one HTTP status code, and
 * {@link GlobalExceptionHandler} turns any of them into our standard JSON error response.
 * Services throw these without knowing anything about HTTP requests or responses.
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
