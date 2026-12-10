package com.yourjavaguy.beanbrawl.match;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** On startup, continues the matches a crash or a restart cut off mid-run (FR-13). */
@Component
class MatchRecovery implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MatchRecovery.class);

    private final MatchService matchService;

    MatchRecovery(MatchService matchService) {
        this.matchService = matchService;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        int resumed = matchService.resumeInterruptedRuns();
        if (resumed > 0) {
            log.info("Resumed {} match(es) from their last checkpoint", resumed);
        }
    }
}
