package com.yourjavaguy.beanbrawl.match.engine;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.contestant.ContestantRoster;
import com.yourjavaguy.beanbrawl.game.Mode;
import com.yourjavaguy.beanbrawl.game.Side;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.ai.agent.AgentRunResult;
import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.ExecutionContextPropagation;
import org.springframework.ai.agent.InteractionRequiredException;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.stereotype.Component;

/**
 * Plays one turn: prompts the contestant whose turn it is as a nested agent, so its
 * streamed text reaches the run's event stream, then scores the reply into a turn record.
 */
@Component
public class TurnPlayer {

    private static final Logger log = LoggerFactory.getLogger(TurnPlayer.class);
    private static final List<Duration> RETRY_BACKOFF = List.of(Duration.ofSeconds(1), Duration.ofSeconds(3));

    private final IdentityScrubber scrubber;

    public TurnPlayer(ContestantRoster roster) {
        this.scrubber = new IdentityScrubber(roster.identifyingNames());
    }

    public IdentityScrubber scrubber() {
        return scrubber;
    }

    public MatchState play(MatchState state, MatchSetup setup, ExecutionContext context) {
        Side side = state.nextSide();
        var contestant = setup.contestant(side);
        var prompt = state.mode() == Mode.REFACTOR_RELAY
                ? TurnPrompts.refactor(setup.challenge(), state, side)
                : TurnPrompts.roast(setup.challenge(), state, side);
        long started = System.nanoTime();
        var reply = callWithRetries(setup, side, prompt, context);
        long latencyMs = Duration.ofNanos(System.nanoTime() - started).toMillis();
        if (reply == null) {
            return state.withTurn(forfeit(state, side, latencyMs), false);
        }
        int inputTokens = tokens(reply.usage(), true);
        int outputTokens = tokens(reply.usage(), false);
        double costUsd = contestant.pricing().costUsd(inputTokens, outputTokens);
        var content = scrubber.scrub(reply.output() == null ? "" : reply.output());
        var turn = state.mode() == Mode.REFACTOR_RELAY
                ? refactorTurn(state, side, content, latencyMs, inputTokens, outputTokens, costUsd)
                : roastTurn(state, side, content, latencyMs, inputTokens, outputTokens, costUsd);
        boolean exceedsBudget = state.tokensUsed() + inputTokens + outputTokens > setup.tokenBudget();
        return state.withTurn(turn, exceedsBudget);
    }

    private AgentRunResult<String> callWithRetries(MatchSetup setup, Side side, String prompt, ExecutionContext context) {
        var agent = setup.contestant(side).requireAgent();
        for (int attempt = 0; ; attempt++) {
            try {
                return agent.nestedResult(prompt, context, "turn", ExecutionContextPropagation.ISOLATED);
            } catch (InteractionRequiredException interruption) {
                throw interruption;
            } catch (RuntimeException failure) {
                if (attempt >= RETRY_BACKOFF.size()) {
                    log.warn("{} corner forfeits its turn after {} failed calls", side, attempt + 1, failure);
                    return null;
                }
                log.info("{} corner model call failed, retrying in {}", side, RETRY_BACKOFF.get(attempt), failure);
                sleep(RETRY_BACKOFF.get(attempt));
            }
        }
    }

    private static TurnRecord refactorTurn(MatchState state, Side side, String content, long latencyMs,
            int inputTokens, int outputTokens, double costUsd) {
        var code = TurnPrompts.extractCode(content);
        var diff = code == null ? new LineDiff("", 0, 0) : LineDiff.between(state.currentCode(), code);
        var outcome = diff.isEmpty() ? TurnOutcome.FORFEIT_EMPTY : TurnOutcome.AWAITING_APPROVAL;
        return new TurnRecord(UUID.randomUUID(), state.nextTurnNumber(), side, content, code, diff.unified(),
                diff.added(), diff.removed(), outcome, latencyMs, inputTokens, outputTokens, costUsd, null, null, null);
    }

    private static TurnRecord roastTurn(MatchState state, Side side, String content, long latencyMs,
            int inputTokens, int outputTokens, double costUsd) {
        var outcome = content.isBlank() ? TurnOutcome.FORFEIT_EMPTY : TurnOutcome.PLAYED;
        return new TurnRecord(UUID.randomUUID(), state.nextTurnNumber(), side, content, null, "", 0, 0, outcome,
                latencyMs, inputTokens, outputTokens, costUsd, null, null, null);
    }

    private static TurnRecord forfeit(MatchState state, Side side, long latencyMs) {
        return new TurnRecord(UUID.randomUUID(), state.nextTurnNumber(), side, "", null, "", 0, 0,
                TurnOutcome.FORFEIT_ERROR, latencyMs, 0, 0, 0, null, null, null);
    }

    private static int tokens(Usage usage, boolean input) {
        if (usage == null) {
            return 0;
        }
        Integer value = input ? usage.getPromptTokens() : usage.getCompletionTokens();
        return value == null ? 0 : value;
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting to retry a model call", exception);
        }
    }
}
