package com.yourjavaguy.beanbrawl.sandbox;

import com.yourjavaguy.beanbrawl.error.BeanBrawlException;

import org.springframework.http.HttpStatus;

public class SandboxUnavailableException extends BeanBrawlException {

    public SandboxUnavailableException(String message, Throwable cause) {
        super(HttpStatus.SERVICE_UNAVAILABLE, message, cause);
    }
}
