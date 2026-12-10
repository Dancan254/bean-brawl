package com.yourjavaguy.beanbrawl.match;

import java.util.List;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Decision;
import com.yourjavaguy.beanbrawl.game.Verdict;
import org.jspecify.annotations.Nullable;

/** Corner names are filled only once the match is revealed. */
public record RevealView(UUID matchId, MatchStatus status, String modeLabel, String challengeTitle, Corner red,
        Corner blue, @Nullable Verdict winner, int redRounds, int blueRounds, List<RoundLine> rounds,
        List<String> callouts, double costUsd, long tokens) {

    public boolean revealed() {
        return status == MatchStatus.REVEALED;
    }

    public record Corner(@Nullable String name, int turns, long averageLatencyMs, double costUsd, long tokens,
            int greenRuns) {
    }

    public record RoundLine(int number, Verdict winner, Decision decidedBy) {
    }
}
