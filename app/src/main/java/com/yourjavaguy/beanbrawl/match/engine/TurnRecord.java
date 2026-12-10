package com.yourjavaguy.beanbrawl.match.engine;

import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Side;
import org.jspecify.annotations.Nullable;

public record TurnRecord(
        UUID id,
        int number,
        Side side,
        String content,
        @Nullable String code,
        String diff,
        int linesAdded,
        int linesRemoved,
        TurnOutcome outcome,
        long latencyMs,
        int inputTokens,
        int outputTokens,
        double costUsd,
        @Nullable Integer testsPassed,
        @Nullable Integer testsTotal,
        @Nullable Boolean buildOk) {

    public TurnRecord withOutcome(TurnOutcome newOutcome) {
        return new TurnRecord(id, number, side, content, code, diff, linesAdded, linesRemoved, newOutcome,
                latencyMs, inputTokens, outputTokens, costUsd, testsPassed, testsTotal, buildOk);
    }

    public TurnRecord withTestResult(TurnOutcome newOutcome, int passed, int total, boolean build) {
        return new TurnRecord(id, number, side, content, code, diff, linesAdded, linesRemoved, newOutcome,
                latencyMs, inputTokens, outputTokens, costUsd, passed, total, build);
    }
}
