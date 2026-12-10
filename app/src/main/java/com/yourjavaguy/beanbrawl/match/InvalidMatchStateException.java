package com.yourjavaguy.beanbrawl.match;

import com.yourjavaguy.beanbrawl.error.BeanBrawlException;

import org.springframework.http.HttpStatus;

public class InvalidMatchStateException extends BeanBrawlException {

    public InvalidMatchStateException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
