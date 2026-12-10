package com.yourjavaguy.beanbrawl.match;

import java.util.UUID;

import com.yourjavaguy.beanbrawl.match.engine.HostPrompt;
import com.yourjavaguy.beanbrawl.match.engine.MatchGraphFactory;
import com.yourjavaguy.beanbrawl.match.engine.MatchSetup;
import com.yourjavaguy.beanbrawl.match.engine.MatchState;
import com.yourjavaguy.beanbrawl.match.live.ArenaFeed;
import com.yourjavaguy.beanbrawl.match.live.ArenaStateAssembler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.ai.agent.AgentEvent;
import org.springframework.ai.agent.AgentRun;
import org.springframework.ai.agent.RunEvent.RunCompletedEvent;
import org.springframework.ai.agent.RunEvent.RunInterruptedEvent;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.ai.agent.graph.NodeEvent.NodeCompletedEvent;
import org.springframework.ai.agent.graph.NodeEvent.NodeStartedEvent;
import org.springframework.ai.agent.model.ModelEvent.ModelFrameEvent;
import org.springframework.ai.chat.model.frame.ChatModelFrame.TextDelta;
import org.springframework.stereotype.Component;

/**
 * Runs match graphs asynchronously. Each run is drained in a plain loop on its own virtual
 * thread: model deltas go to the live feed, completed steps to the database, and an
 * interrupt parks the match until the host answers through {@link #resume}.
 */
@Component
public class MatchRunner {

    private static final Logger log = LoggerFactory.getLogger(MatchRunner.class);

    private final MatchGraphFactory graphFactory;
    private final MatchRecorder recorder;
    private final ArenaFeed feed;
    private final ArenaStateAssembler assembler;

    public MatchRunner(MatchGraphFactory graphFactory, MatchRecorder recorder, ArenaFeed feed,
            ArenaStateAssembler assembler) {
        this.graphFactory = graphFactory;
        this.recorder = recorder;
        this.feed = feed;
        this.assembler = assembler;
    }

    /** Starts a match, or continues it after its last checkpoint when it ran before a crash. */
    public void start(MatchSetup setup, MatchState initial) {
        var run = graphFactory.create(setup).run(initial, runId(setup.matchId()), true);
        drainInBackground(setup, run);
    }

    public void resume(MatchSetup setup, Object hostDecision) {
        var run = graphFactory.create(setup).resumeRun(runId(setup.matchId()), hostDecision);
        drainInBackground(setup, run);
    }

    private void drainInBackground(MatchSetup setup, AgentRun<MatchState> run) {
        Thread.ofVirtual().name("match-" + setup.matchId()).start(() -> drain(setup, run));
    }

    private void drain(MatchSetup setup, AgentRun<MatchState> run) {
        try (run) {
            var events = run.events();
            while (events.receiveNext()) {
                handle(setup, events.next());
            }
        } catch (Exception failure) {
            log.error("Match {} stopped", setup.matchId(), failure);
            recorder.markStatus(setup.matchId(), MatchStatus.FAILED);
            refresh(setup.matchId());
        }
    }

    private void handle(MatchSetup setup, AgentEvent event) {
        var matchId = setup.matchId();
        switch (event) {
            case NodeStartedEvent(var path, var node, var input)
                    when "playTurn".equals(node) && input instanceof MatchState state ->
                feed.turnStarted(matchId, state.nextSide(), state.nextTurnNumber());
            case ModelFrameEvent(var path, TextDelta(var text)) -> feed.delta(matchId, text);
            case NodeCompletedEvent(var path, var node, var output) when output instanceof MatchState state -> {
                recorder.record(setup, state, MatchStatus.RUNNING);
                refresh(matchId);
            }
            case RunInterruptedEvent(var path, var runId, var payload) when payload instanceof HostPrompt prompt -> {
                var status = prompt.kind() == HostPrompt.Kind.APPROVAL
                        ? MatchStatus.AWAITING_APPROVAL
                        : MatchStatus.AWAITING_VOTE;
                recorder.markStatus(matchId, status);
                refresh(matchId);
            }
            case RunCompletedEvent completed when completed.result().output() instanceof MatchState state -> {
                recorder.record(setup, state, MatchStatus.FINISHED);
                refresh(matchId);
            }
            default -> {
            }
        }
    }

    private void refresh(UUID matchId) {
        feed.refresh(matchId, assembler.assemble(matchId));
    }

    private static RunIdentification runId(UUID matchId) {
        return new RunIdentification(matchId.toString(), matchId.toString());
    }
}
