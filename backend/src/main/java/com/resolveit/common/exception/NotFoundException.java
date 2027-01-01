package com.resolveit.common.exception;

import org.springframework.http.HttpStatus;

/** 404: the thing doesn't exist, or the caller isn't allowed to know it exists. */
public class NotFoundException extends ApiException {

    public NotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
