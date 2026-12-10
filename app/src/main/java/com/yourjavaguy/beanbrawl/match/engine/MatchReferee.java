package com.yourjavaguy.beanbrawl.match.engine;

import java.util.List;

import com.yourjavaguy.beanbrawl.game.Decision;
import com.yourjavaguy.beanbrawl.game.Mode;
import com.yourjavaguy.beanbrawl.game.Side;
import com.yourjavaguy.beanbrawl.game.Verdict;
import com.yourjavaguy.beanbrawl.sandbox.SandboxResult;

/** The rules of a match, as pure functions of the match state: no model, no sandbox, no database. */
public final class MatchReferee {

    private MatchReferee() {
    }

    public static MatchState applyApproval(MatchState state, ApprovalDecision decision) {
        var outcome = decision.approved() ? TurnOutcome.APPROVED : TurnOutcome.REJECTED;
        return state.withLastTurn(state.lastTurn().withOutcome(outcome));
    }

    public static MatchState applyTests(MatchState state, SandboxResult result) {
        var turn = state.lastTurn();
        if (result.isGreen()) {
            var applied = turn.withTestResult(TurnOutcome.APPLIED, result.testsPassed(), result.testsTotal(), true);
            return state.withLastTurn(applied).withCurrentCode(turn.code());
        }
        var outcome = result.buildOk() && !result.timedOut() ? TurnOutcome.BROKE_TESTS : TurnOutcome.BROKE_BUILD;
        return state.withLastTurn(turn.withTestResult(outcome, result.testsPassed(), result.testsTotal(), result.buildOk()));
    }

    public static MatchState judge(MatchState state) {
        if (state.budgetExceeded()) {
            return state.withRoundStatus(RoundStatus.DECIDED, new RoundVerdict(Verdict.DRAW, Decision.BUDGET));
        }
        var turn = state.lastTurn();
        if (state.mode() == Mode.REFACTOR_RELAY && turn.outcome().isBreak()) {
            var winner = Verdict.of(turn.side().opponent());
            return state.withRoundStatus(RoundStatus.DECIDED, new RoundVerdict(winner, Decision.TESTS));
        }
        if (state.turns().size() >= state.mode().turnCap()) {
            return state.withRoundStatus(RoundStatus.NEEDS_VOTE, null);
        }
        return state.withRoundStatus(RoundStatus.PLAYING, null);
    }

    /**
     * A vote decides the round. In Roast My Code, roasts marked inaccurate are voided: a side
     * whose roasts are all void cannot win, and the round is a draw when both sides are void.
     */
    public static MatchState applyVote(MatchState state, VoteDecision vote) {
        var turns = state.turns().stream()
                .map(turn -> vote.inaccurateTurnNumbers().contains(turn.number())
                        ? turn.withOutcome(TurnOutcome.INACCURATE)
                        : turn)
                .toList();
        var voted = state.withTurns(turns);
        if (state.mode() != Mode.ROAST_MY_CODE) {
            return voted.withRoundStatus(RoundStatus.DECIDED, new RoundVerdict(Verdict.of(vote.chosenSide()), Decision.VOTE));
        }
        boolean chosenStands = hasAccurateRoast(turns, vote.chosenSide());
        boolean opponentStands = hasAccurateRoast(turns, vote.chosenSide().opponent());
        if (chosenStands) {
            return voted.withRoundStatus(RoundStatus.DECIDED, new RoundVerdict(Verdict.of(vote.chosenSide()), Decision.VOTE));
        }
        if (opponentStands) {
            var winner = Verdict.of(vote.chosenSide().opponent());
            return voted.withRoundStatus(RoundStatus.DECIDED, new RoundVerdict(winner, Decision.FORFEIT));
        }
        return voted.withRoundStatus(RoundStatus.DECIDED, new RoundVerdict(Verdict.DRAW, Decision.FORFEIT));
    }

    public static MatchState closeRound(MatchState state, String sourceCode) {
        var verdict = state.pendingVerdict();
        if (verdict == null) {
            throw new IllegalStateException("Round " + state.roundNumber() + " closed without a verdict");
        }
        var result = new RoundResult(state.roundNumber(), state.firstSide(), verdict.winner(), verdict.decidedBy(),
                state.turns());
        var finished = state.finish(result);
        if (finished.matchOver()) {
            return finished;
        }
        return state.nextRound(result, sourceCode);
    }

    private static boolean hasAccurateRoast(List<TurnRecord> turns, Side side) {
        return turns.stream()
                .anyMatch(turn -> turn.side() == side && turn.outcome() == TurnOutcome.PLAYED);
    }
}
