package com.yourjavaguy.beanbrawl.match;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.challenge.ChallengeService;
import com.yourjavaguy.beanbrawl.game.Mode;
import com.yourjavaguy.beanbrawl.game.Side;
import com.yourjavaguy.beanbrawl.scoreboard.ScoreboardEntry;
import com.yourjavaguy.beanbrawl.scoreboard.ScoreboardRepository;
import com.yourjavaguy.beanbrawl.support.BaseIntegrationTest;
import com.yourjavaguy.beanbrawl.web.api.MatchCreatedResponse;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

class RoastMatchIntegrationTest extends BaseIntegrationTest {

    @Autowired
    RestTestClient client;

    @Autowired
    MatchRepository matchRepository;

    @Autowired
    ChallengeService challengeService;

    @Autowired
    ScoreboardRepository scoreboardRepository;

    @Test
    void should_wait_for_blind_vote_after_four_roasts() {
        var matchId = startRoastMatch();

        awaitStatus(matchId, MatchStatus.AWAITING_VOTE);
    }

    @Test
    void should_keep_model_names_out_of_arena_before_reveal() {
        var matchId = startRoastMatch();
        awaitStatus(matchId, MatchStatus.AWAITING_VOTE);

        var arena = client.get().uri("/api/matches/{id}", matchId).exchange()
                .expectStatus().isOk().returnResult(String.class).getResponseBody();

        assertThat(arena).doesNotContainIgnoringCase("claude").doesNotContainIgnoringCase("kimi");
    }

    @Test
    void should_book_win_for_red_contestant_when_red_wins_two_votes() {
        var matchId = startRoastMatch();
        voteRound(matchId, 1, Side.RED);
        voteRound(matchId, 2, Side.RED);
        awaitStatus(matchId, MatchStatus.FINISHED);
        var redModel = matchRepository.findById(matchId).orElseThrow().redModel();
        int winsBefore = roastWins(redModel);

        client.post().uri("/api/matches/{id}/reveal", matchId).exchange().expectStatus().isOk();

        assertThat(roastWins(redModel)).isEqualTo(winsBefore + 1);
    }

    private int roastWins(String contestantId) {
        return scoreboardRepository.findByContestantIdAndMode(contestantId, Mode.ROAST_MY_CODE.name())
                .map(ScoreboardEntry::wins).orElse(0);
    }

    @Test
    void should_serve_result_card_after_reveal() {
        var matchId = startRoastMatch();
        voteRound(matchId, 1, Side.BLUE);
        voteRound(matchId, 2, Side.BLUE);
        awaitStatus(matchId, MatchStatus.FINISHED);
        client.post().uri("/api/matches/{id}/reveal", matchId).exchange().expectStatus().isOk();

        client.get().uri("/api/matches/{id}/card.png", matchId).exchange()
                .expectStatus().isOk()
                .expectHeader().contentType(MediaType.IMAGE_PNG);
    }

    @Test
    void should_reject_vote_when_round_is_not_waiting_for_one() {
        var matchId = startRoastMatch();
        awaitStatus(matchId, MatchStatus.AWAITING_VOTE);

        client.post().uri("/api/matches/{id}/rounds/{n}/vote", matchId, 2)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("chosenSide", "RED"))
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT);
    }

    private UUID startRoastMatch() {
        var challenge = challengeService.listByMode(Mode.ROAST_MY_CODE).getFirst();
        var request = Map.of("mode", "ROAST_MY_CODE", "challengeId", challenge.id(), "fighterOne", "random",
                "fighterTwo", "random");
        return client.post().uri("/api/matches").contentType(MediaType.APPLICATION_JSON).body(request).exchange()
                .expectStatus().isCreated()
                .returnResult(MatchCreatedResponse.class).getResponseBody().id();
    }

    private void voteRound(UUID matchId, int round, Side side) {
        awaitStatus(matchId, MatchStatus.AWAITING_VOTE);
        client.post().uri("/api/matches/{id}/rounds/{n}/vote", matchId, round)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("chosenSide", side.name(), "inaccurateTurnIds", List.of()))
                .exchange()
                .expectStatus().isAccepted();
    }

    private void awaitStatus(UUID matchId, MatchStatus status) {
        await().atMost(Duration.ofSeconds(30))
                .until(() -> matchRepository.findById(matchId).orElseThrow().status() == status);
    }
}
