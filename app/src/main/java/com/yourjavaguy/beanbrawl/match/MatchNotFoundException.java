package com.yourjavaguy.beanbrawl.match;

import java.util.UUID;

import com.yourjavaguy.beanbrawl.error.BeanBrawlException;

import org.springframework.http.HttpStatus;

public class MatchNotFoundException extends BeanBrawlException {

    public MatchNotFoundException(UUID id) {
        super(HttpStatus.NOT_FOUND, "No match with id " + id);
    }
}
