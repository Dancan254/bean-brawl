package com.yourjavaguy.beanbrawl.match;

import java.time.Duration;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.challenge.ChallengeService;
import com.yourjavaguy.beanbrawl.game.Decision;
import com.yourjavaguy.beanbrawl.game.Mode;
import com.yourjavaguy.beanbrawl.game.Verdict;
import com.yourjavaguy.beanbrawl.match.engine.TurnOutcome;
import com.yourjavaguy.beanbrawl.support.BaseIntegrationTest;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/** Runs Refactor Relay turns through the real Docker sandbox. The sparring partner breaks the build on turn 2. */
class RefactorRelayIntegrationTest extends BaseIntegrationTest {

    @Autowired
    MatchService matchService;

    @Autowired
    MatchRepository matchRepository;

    @Autowired
    TurnRepository turnRepository;

    @Autowired
    RoundRepository roundRepository;

    @Autowired
    ChallengeService challengeService;

    @Test
    void should_wait_for_host_approval_before_running_code() {
        var matchId = startRelay();

        awaitStatus(matchId, MatchStatus.AWAITING_APPROVAL);

        assertThat(turnRepository.findByMatchIdOrderByRoundNumberAscNumberAsc(matchId).getLast().outcome())
                .isEqualTo(TurnOutcome.AWAITING_APPROVAL);
    }

    @Test
    void should_carry_green_code_forward_when_approved_turn_passes_tests() {
        var matchId = startRelay();
        approvePendingTurn(matchId);

        awaitStatus(matchId, MatchStatus.AWAITING_APPROVAL);

        var first = turnRepository.findByMatchIdOrderByRoundNumberAscNumberAsc(matchId).getFirst();
        assertThat(first.outcome()).isEqualTo(TurnOutcome.APPLIED);
    }

    @Test
    void should_lose_round_when_turn_breaks_build() {
        var matchId = startRelay();
        approvePendingTurn(matchId);
        approvePendingTurn(matchId);

        await().atMost(Duration.ofSeconds(90)).until(() -> roundRepository.findByMatchIdAndNumber(matchId, 1)
                .map(round -> round.winnerSide() != null).orElse(false));

        var round = roundRepository.findByMatchIdAndNumber(matchId, 1).orElseThrow();
        assertThat(round.decidedBy()).isEqualTo(Decision.TESTS);
        assertThat(round.winnerSide()).isEqualTo(Verdict.RED);
    }

    @Test
    void should_forfeit_turn_without_running_code_when_host_rejects() {
        var matchId = startRelay();
        awaitStatus(matchId, MatchStatus.AWAITING_APPROVAL);
        var pending = turnRepository.findByMatchIdOrderByRoundNumberAscNumberAsc(matchId).getLast();

        matchService.approve(matchId, pending.id(), false);

        await().atMost(Duration.ofSeconds(30)).until(() -> turnRepository.findById(pending.id())
                .map(turn -> turn.outcome() == TurnOutcome.REJECTED).orElse(false));
    }

    private UUID startRelay() {
        var challenge = challengeService.listByMode(Mode.REFACTOR_RELAY).getFirst();
        return matchService.create(new CreateMatchCommand(Mode.REFACTOR_RELAY, challenge.id(), "random", "random"));
    }

    private void approvePendingTurn(UUID matchId) {
        awaitStatus(matchId, MatchStatus.AWAITING_APPROVAL);
        var pending = turnRepository.findByMatchIdOrderByRoundNumberAscNumberAsc(matchId).getLast();
        matchService.approve(matchId, pending.id(), true);
    }

    private void awaitStatus(UUID matchId, MatchStatus status) {
        await().atMost(Duration.ofSeconds(90))
                .until(() -> matchRepository.findById(matchId).orElseThrow().status() == status);
    }
}
