package com.yourjavaguy.beanbrawl.match.engine;

import java.util.List;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Decision;
import com.yourjavaguy.beanbrawl.game.Mode;
import com.yourjavaguy.beanbrawl.game.Side;
import com.yourjavaguy.beanbrawl.game.Verdict;
import com.yourjavaguy.beanbrawl.sandbox.SandboxResult;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MatchRefereeTest {

    private static final String SOURCE = "class Original {}";

    @Test
    void should_alternate_sides_starting_with_first_side() {
        var state = relay().withTurn(turn(1, Side.RED, TurnOutcome.APPLIED), false);

        assertThat(state.nextSide()).isEqualTo(Side.BLUE);
    }

    @Test
    void should_award_round_to_opponent_when_turn_breaks_build() {
        var state = relay().withTurn(turn(1, Side.RED, TurnOutcome.APPROVED), false);

        var judged = MatchReferee.judge(MatchReferee.applyTests(state, new SandboxResult(false, 0, 0, false, "")));

        assertThat(judged.pendingVerdict()).isEqualTo(new RoundVerdict(Verdict.BLUE, Decision.TESTS));
    }

    @Test
    void should_carry_code_forward_when_tests_pass() {
        var state = relay().withTurn(turn(1, Side.RED, TurnOutcome.APPROVED), false);

        var tested = MatchReferee.applyTests(state, new SandboxResult(true, 5, 5, false, ""));

        assertThat(tested.currentCode()).isEqualTo("class Red1 {}");
    }

    @Test
    void should_ask_for_vote_when_turn_cap_reached_without_break() {
        var state = relay();
        for (int number = 1; number <= Mode.REFACTOR_RELAY.turnCap(); number++) {
            state = state.withTurn(turn(number, state.nextSide(), TurnOutcome.APPLIED), false);
        }

        assertThat(MatchReferee.judge(state).roundStatus()).isEqualTo(RoundStatus.NEEDS_VOTE);
    }

    @Test
    void should_keep_playing_when_turn_forfeits() {
        var state = relay().withTurn(turn(1, Side.RED, TurnOutcome.FORFEIT_EMPTY), false);

        assertThat(MatchReferee.judge(state).roundStatus()).isEqualTo(RoundStatus.PLAYING);
    }

    @Test
    void should_end_match_as_draw_when_token_budget_exceeded() {
        var state = relay().withTurn(turn(1, Side.RED, TurnOutcome.AWAITING_APPROVAL), true);

        var closed = MatchReferee.closeRound(MatchReferee.judge(state), SOURCE);

        assertThat(closed.matchOver()).isTrue();
        assertThat(closed.matchWinner()).isEqualTo(Verdict.DRAW);
    }

    @Test
    void should_give_round_to_opponent_when_voted_roasts_are_all_inaccurate() {
        var state = roastRound();

        var voted = MatchReferee.applyVote(state, new VoteDecision(Side.RED, List.of(1, 3)));

        assertThat(voted.pendingVerdict()).isEqualTo(new RoundVerdict(Verdict.BLUE, Decision.FORFEIT));
    }

    @Test
    void should_call_draw_when_every_roast_is_inaccurate() {
        var state = roastRound();

        var voted = MatchReferee.applyVote(state, new VoteDecision(Side.BLUE, List.of(1, 2, 3, 4)));

        assertThat(voted.pendingVerdict().winner()).isEqualTo(Verdict.DRAW);
    }

    @Test
    void should_swap_first_side_and_reset_code_when_next_round_starts() {
        var state = relay().withTurn(turn(1, Side.RED, TurnOutcome.BROKE_BUILD), false);

        var next = MatchReferee.closeRound(MatchReferee.judge(state), SOURCE);

        assertThat(next.roundNumber()).isEqualTo(2);
        assertThat(next.firstSide()).isEqualTo(Side.BLUE);
        assertThat(next.currentCode()).isEqualTo(SOURCE);
    }

    @Test
    void should_finish_match_when_a_side_wins_two_rounds() {
        var state = relay();
        for (int round = 0; round < 2; round++) {
            state = state.withTurn(turn(1, Side.RED, TurnOutcome.BROKE_TESTS), false);
            state = MatchReferee.closeRound(MatchReferee.judge(state), SOURCE);
        }

        assertThat(state.matchOver()).isTrue();
    }

    private static MatchState relay() {
        return MatchState.start(UUID.randomUUID(), Mode.REFACTOR_RELAY, SOURCE);
    }

    private static MatchState roastRound() {
        var state = MatchState.start(UUID.randomUUID(), Mode.ROAST_MY_CODE, SOURCE);
        for (int number = 1; number <= 4; number++) {
            state = state.withTurn(turn(number, state.nextSide(), TurnOutcome.PLAYED), false);
        }
        return state;
    }

    private static TurnRecord turn(int number, Side side, TurnOutcome outcome) {
        var code = "class " + side.label() + number + " {}";
        return new TurnRecord(UUID.randomUUID(), number, side, code, code, "", 1, 1, outcome, 100, 10, 10, 0.001,
                null, null, null);
    }
}
