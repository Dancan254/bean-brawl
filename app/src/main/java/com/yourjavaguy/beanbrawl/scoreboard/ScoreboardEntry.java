package com.yourjavaguy.beanbrawl.scoreboard;

import java.math.BigDecimal;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

/** One contestant's record in one mode, or across all modes when the mode is {@code ALL}. */
@Table("scoreboard_entry")
public record ScoreboardEntry(
        @Id @Nullable UUID id,
        String contestantId,
        String mode,
        int wins,
        int losses,
        int draws,
        BigDecimal rating,
        int turns,
        long totalLatencyMs,
        BigDecimal totalCostUsd) {

    public static final String ALL_MODES = "ALL";
    public static final BigDecimal STARTING_RATING = BigDecimal.valueOf(1500);

    public static ScoreboardEntry fresh(String contestantId, String mode) {
        return new ScoreboardEntry(null, contestantId, mode, 0, 0, 0, STARTING_RATING, 0, 0, BigDecimal.ZERO);
    }

    public ScoreboardEntry withId(UUID newId) {
        return new ScoreboardEntry(newId, contestantId, mode, wins, losses, draws, rating, turns, totalLatencyMs,
                totalCostUsd);
    }

    public int matches() {
        return wins + losses + draws;
    }
}
