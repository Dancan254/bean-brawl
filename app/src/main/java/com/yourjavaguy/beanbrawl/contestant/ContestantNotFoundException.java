package com.yourjavaguy.beanbrawl.contestant;

import com.yourjavaguy.beanbrawl.error.BeanBrawlException;

import org.springframework.http.HttpStatus;

public class ContestantNotFoundException extends BeanBrawlException {

    public ContestantNotFoundException(String id) {
        super(HttpStatus.NOT_FOUND, "No contestant '%s' in the roster".formatted(id));
    }
}
