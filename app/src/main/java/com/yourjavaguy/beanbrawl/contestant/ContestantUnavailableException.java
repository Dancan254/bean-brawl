package com.yourjavaguy.beanbrawl.contestant;

import com.yourjavaguy.beanbrawl.error.BeanBrawlException;

import org.springframework.http.HttpStatus;

public class ContestantUnavailableException extends BeanBrawlException {

    public ContestantUnavailableException(String id) {
        super(HttpStatus.UNPROCESSABLE_CONTENT, "Contestant '%s' has no API key configured".formatted(id));
    }
}
