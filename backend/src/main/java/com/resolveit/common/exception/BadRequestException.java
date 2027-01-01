package com.resolveit.common.exception;

import org.springframework.http.HttpStatus;

/** 400: the request is understood but breaks a business rule (e.g. missing resolution note). */
public class BadRequestException extends ApiException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
