package com.resolveit.common.exception;

import org.springframework.http.HttpStatus;

/** 401: not logged in, bad credentials, or the account was deactivated. */
public class UnauthorizedException extends ApiException {

    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}
