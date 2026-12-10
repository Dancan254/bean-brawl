package com.yourjavaguy.beanbrawl.scoreboard;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record ScoreboardView(@Nullable String mode, String modeLabel, List<Row> rows, List<String> contestants,
        List<List<String>> headToHead) {

    public record Row(int rank, String contestantId, String name, boolean enabled, int rating, int wins, int losses,
            int draws, int winRatePercent, long averageLatencyMs, double averageCostUsd) {
    }
}
