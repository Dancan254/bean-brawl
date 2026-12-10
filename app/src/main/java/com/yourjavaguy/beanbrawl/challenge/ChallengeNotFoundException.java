package com.yourjavaguy.beanbrawl.challenge;

import java.util.UUID;

import com.yourjavaguy.beanbrawl.error.BeanBrawlException;

import org.springframework.http.HttpStatus;

public class ChallengeNotFoundException extends BeanBrawlException {

    public ChallengeNotFoundException(UUID id) {
        super(HttpStatus.NOT_FOUND, "No challenge with id " + id);
    }
}
