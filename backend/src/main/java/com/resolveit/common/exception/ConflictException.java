package com.resolveit.common.exception;

import org.springframework.http.HttpStatus;

/** 409: the request clashes with the current state (e.g. an illegal status transition). */
public class ConflictException extends ApiException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
