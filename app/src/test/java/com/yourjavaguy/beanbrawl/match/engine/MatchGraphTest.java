package com.yourjavaguy.beanbrawl.match.engine;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.challenge.Challenge;
import com.yourjavaguy.beanbrawl.challenge.Difficulty;
import com.yourjavaguy.beanbrawl.config.BeanBrawlProperties;
import com.yourjavaguy.beanbrawl.contestant.ChatModelFactory;
import com.yourjavaguy.beanbrawl.contestant.Contestant;
import com.yourjavaguy.beanbrawl.contestant.ContestantRoster;
import com.yourjavaguy.beanbrawl.contestant.Pricing;
import com.yourjavaguy.beanbrawl.game.Mode;
import com.yourjavaguy.beanbrawl.game.Side;
import com.yourjavaguy.beanbrawl.game.Verdict;
import com.yourjavaguy.beanbrawl.sandbox.SandboxRunner;
import org.junit.jupiter.api.Test;

import org.springframework.ai.agent.InteractionRequiredException;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.ai.agent.chatclient.ChatClientAgent;
import org.springframework.ai.agent.checkpoint.InMemoryCheckpointStore;
import org.springframework.ai.agent.test.ScriptedChatModel;
import org.springframework.ai.chat.client.ChatClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/** The match graph on the Spring AI Agent test double: no network, no database, no sandbox. */
class MatchGraphTest {

    private static final String ROAST = "Field injection and a swallowed exception: a classic.";

    @Test
    void should_pause_for_blind_vote_after_four_roasts() {
        var setup = roastSetup();
        var agent = graphFactory().create(setup);

        var interruption = catchThrowableOfType(InteractionRequiredException.class,
                () -> agent.result(MatchState.start(setup.matchId(), Mode.ROAST_MY_CODE, "class A {}"), runId(setup)));

        assertThat(interruption.getPayload()).isEqualTo(new HostPrompt(HostPrompt.Kind.VOTE, 1, 4));
    }

    @Test
    void should_finish_match_when_red_wins_two_votes() {
        var setup = roastSetup();
        var factory = graphFactory();
        var runId = runId(setup);
        catchThrowableOfType(InteractionRequiredException.class,
                () -> factory.create(setup).result(MatchState.start(setup.matchId(), Mode.ROAST_MY_CODE, "class A {}"), runId));
        catchThrowableOfType(InteractionRequiredException.class,
                () -> factory.create(setup).resumeResult(runId, new VoteDecision(Side.RED, List.of())));

        var finished = factory.create(setup).resumeResult(runId, new VoteDecision(Side.RED, List.of())).output();

        assertThat(finished.matchWinner()).isEqualTo(Verdict.RED);
    }

    private static MatchGraphFactory graphFactory() {
        var properties = new BeanBrawlProperties(4000, 100_000, Path.of("build"),
                new BeanBrawlProperties.Sandbox("unused", Duration.ofSeconds(1), "1", "64m", Path.of("build")), List.of());
        var roster = new ContestantRoster(properties, new ChatModelFactory());
        return new MatchGraphFactory(new TurnPlayer(roster), new SandboxRunner(properties), new InMemoryCheckpointStore());
    }

    private static MatchSetup roastSetup() {
        var challenge = new Challenge(UUID.randomUUID(), "roast", Mode.ROAST_MY_CODE, "Roast", "A roast",
                Difficulty.EASY, "A.java", "class A {}", null, null);
        return new MatchSetup(UUID.randomUUID(), challenge, contestant("red"), contestant("blue"), 100_000);
    }

    private static Contestant contestant(String id) {
        var model = new ScriptedChatModel().usage(100, 40);
        for (int reply = 0; reply < 8; reply++) {
            model.reply(ROAST);
        }
        return new Contestant(id, id, id, new Pricing(BigDecimal.ONE, BigDecimal.ONE),
                ChatClientAgent.of(ChatClient.create(model)));
    }

    private static RunIdentification runId(MatchSetup setup) {
        return new RunIdentification(setup.matchId().toString(), setup.matchId().toString());
    }
}
