package com.yourjavaguy.beanbrawl.match;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Mode;
import com.yourjavaguy.beanbrawl.game.Side;
import com.yourjavaguy.beanbrawl.game.Verdict;
import org.jspecify.annotations.Nullable;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("match")
public record Match(
        @Id @Nullable UUID id,
        Mode mode,
        UUID challengeId,
        String redModel,
        String blueModel,
        MatchStatus status,
        @Nullable Verdict winner,
        int redRounds,
        int blueRounds,
        long totalTokens,
        BigDecimal costUsd,
        Instant createdAt,
        @Nullable Instant revealedAt) {

    public static Match create(Mode mode, UUID challengeId, String redModel, String blueModel, Instant now) {
        return new Match(null, mode, challengeId, redModel, blueModel, MatchStatus.RUNNING, null, 0, 0, 0,
                BigDecimal.ZERO, now, null);
    }

    public Match withId(UUID newId) {
        return new Match(newId, mode, challengeId, redModel, blueModel, status, winner, redRounds, blueRounds,
                totalTokens, costUsd, createdAt, revealedAt);
    }

    public String model(Side side) {
        return side == Side.RED ? redModel : blueModel;
    }
}
