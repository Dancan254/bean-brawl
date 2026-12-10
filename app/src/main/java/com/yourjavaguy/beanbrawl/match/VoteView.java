package com.yourjavaguy.beanbrawl.match;

import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

public record VoteView(UUID matchId, int roundNumber, String modeLabel, String challengeTitle, boolean roast,
        boolean open, List<Entry> red, List<Entry> blue) {

    public record Entry(UUID turnId, int number, String content, String outcome, long latencyMs, double costUsd,
            @Nullable Integer testsPassed, @Nullable Integer testsTotal, int linesAdded, int linesRemoved) {
    }
}
