package com.yourjavaguy.beanbrawl.error;

import org.springframework.http.HttpStatus;

public abstract class BeanBrawlException extends RuntimeException {

    private final HttpStatus status;

    protected BeanBrawlException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    protected BeanBrawlException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
