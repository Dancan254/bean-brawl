package com.yourjavaguy.beanbrawl.match;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Side;
import com.yourjavaguy.beanbrawl.match.engine.TurnOutcome;
import org.jspecify.annotations.Nullable;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("turn")
public record Turn(
        @Id UUID id,
        UUID roundId,
        UUID matchId,
        int roundNumber,
        int number,
        Side side,
        String model,
        String content,
        String diff,
        TurnOutcome outcome,
        long latencyMs,
        int inputTokens,
        int outputTokens,
        BigDecimal costUsd,
        @Nullable Integer testsPassed,
        @Nullable Integer testsTotal,
        @Nullable Boolean buildOk,
        Instant createdAt) {

    public int linesAdded() {
        return (int) diff.lines().filter(line -> line.startsWith("+ ")).count();
    }

    public int linesRemoved() {
        return (int) diff.lines().filter(line -> line.startsWith("- ")).count();
    }
}
