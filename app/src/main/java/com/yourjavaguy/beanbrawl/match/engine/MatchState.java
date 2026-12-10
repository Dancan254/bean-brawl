package com.yourjavaguy.beanbrawl.match.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Mode;
import com.yourjavaguy.beanbrawl.game.Side;
import com.yourjavaguy.beanbrawl.game.Verdict;
import org.jspecify.annotations.Nullable;

/**
 * Value flowing through every node of the match graph, saved in each checkpoint.
 * Helper methods avoid get/is prefixes so the checkpoint JSON only holds the components.
 */
public record MatchState(
        UUID matchId,
        Mode mode,
        int roundNumber,
        Side firstSide,
        String currentCode,
        List<TurnRecord> turns,
        List<RoundResult> rounds,
        RoundStatus roundStatus,
        @Nullable RoundVerdict pendingVerdict,
        long tokensUsed,
        boolean budgetExceeded) {

    public static final int ROUNDS_TO_WIN = 2;
    public static final int MAX_ROUNDS = 3;

    public static MatchState start(UUID matchId, Mode mode, String sourceCode) {
        return new MatchState(matchId, mode, 1, Side.RED, sourceCode, List.of(), List.of(), RoundStatus.PLAYING,
                null, 0, false);
    }

    public Side nextSide() {
        return turns.size() % 2 == 0 ? firstSide : firstSide.opponent();
    }

    public int nextTurnNumber() {
        return turns.size() + 1;
    }

    public TurnRecord lastTurn() {
        if (turns.isEmpty()) {
            throw new IllegalStateException("Round " + roundNumber + " has no turn yet");
        }
        return turns.getLast();
    }

    public int roundsWonBy(Side side) {
        return (int) rounds.stream().filter(round -> round.winner().isWonBy(side)).count();
    }

    public boolean matchOver() {
        return budgetExceeded || rounds.size() >= MAX_ROUNDS
                || roundsWonBy(Side.RED) >= ROUNDS_TO_WIN || roundsWonBy(Side.BLUE) >= ROUNDS_TO_WIN;
    }

    public Verdict matchWinner() {
        if (budgetExceeded) {
            return Verdict.DRAW;
        }
        int red = roundsWonBy(Side.RED);
        int blue = roundsWonBy(Side.BLUE);
        if (red == blue) {
            return Verdict.DRAW;
        }
        return red > blue ? Verdict.RED : Verdict.BLUE;
    }

    public double costUsd() {
        double finished = rounds.stream().flatMap(round -> round.turns().stream()).mapToDouble(TurnRecord::costUsd).sum();
        return finished + turns.stream().mapToDouble(TurnRecord::costUsd).sum();
    }

    public MatchState withTurn(TurnRecord turn, boolean exceedsBudget) {
        var updated = new ArrayList<>(turns);
        updated.add(turn);
        return new MatchState(matchId, mode, roundNumber, firstSide, currentCode, List.copyOf(updated), rounds,
                roundStatus, pendingVerdict, tokensUsed + turn.inputTokens() + turn.outputTokens(),
                budgetExceeded || exceedsBudget);
    }

    public MatchState withLastTurn(TurnRecord turn) {
        var updated = new ArrayList<>(turns);
        updated.set(updated.size() - 1, turn);
        return new MatchState(matchId, mode, roundNumber, firstSide, currentCode, List.copyOf(updated), rounds,
                roundStatus, pendingVerdict, tokensUsed, budgetExceeded);
    }

    public MatchState withTurns(List<TurnRecord> updatedTurns) {
        return new MatchState(matchId, mode, roundNumber, firstSide, currentCode, List.copyOf(updatedTurns), rounds,
                roundStatus, pendingVerdict, tokensUsed, budgetExceeded);
    }

    public MatchState withCurrentCode(String code) {
        return new MatchState(matchId, mode, roundNumber, firstSide, code, turns, rounds, roundStatus,
                pendingVerdict, tokensUsed, budgetExceeded);
    }

    public MatchState withRoundStatus(RoundStatus status, @Nullable RoundVerdict verdict) {
        return new MatchState(matchId, mode, roundNumber, firstSide, currentCode, turns, rounds, status, verdict,
                tokensUsed, budgetExceeded);
    }

    public MatchState nextRound(RoundResult finished, String sourceCode) {
        var updated = new ArrayList<>(rounds);
        updated.add(finished);
        return new MatchState(matchId, mode, roundNumber + 1, firstSide.opponent(), sourceCode, List.of(),
                List.copyOf(updated), RoundStatus.PLAYING, null, tokensUsed, budgetExceeded);
    }

    public MatchState finish(RoundResult finished) {
        var updated = new ArrayList<>(rounds);
        updated.add(finished);
        return new MatchState(matchId, mode, roundNumber, firstSide, currentCode, List.of(), List.copyOf(updated),
                RoundStatus.DECIDED, null, tokensUsed, budgetExceeded);
    }
}
