package com.yourjavaguy.beanbrawl.match;

import java.util.UUID;

public record MatchSummary(UUID id, String modeLabel, String challengeTitle, MatchStatus status, int redRounds,
        int blueRounds, String billing) {
}
