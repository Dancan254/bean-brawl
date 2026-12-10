package com.yourjavaguy.beanbrawl.match.engine;

import java.util.function.BiFunction;

import com.yourjavaguy.beanbrawl.game.Mode;
import com.yourjavaguy.beanbrawl.match.engine.HostPrompt.Kind;
import com.yourjavaguy.beanbrawl.sandbox.SandboxRunner;

import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.InteractionRequiredException;
import org.springframework.ai.agent.checkpoint.CheckpointFeature;
import org.springframework.ai.agent.checkpoint.CheckpointStore;
import org.springframework.ai.agent.graph.GraphAgent;
import org.springframework.ai.agent.graph.builtins.AgentNodes;
import org.springframework.ai.graph.Graph;
import org.springframework.ai.graph.Node;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

/**
 * Wires a match as a GraphAgent. Every node takes and returns the {@link MatchState}:
 *
 * <pre>
 * start → playTurn → [awaitApproval → runTests] → judge → playTurn (next turn)
 *                                                       → awaitVote → closeRound
 *                                                       → closeRound → playTurn (next round) | end
 * </pre>
 *
 * The two host gates pause the run like {@code AgentNodes.interrupt}, but keep the match
 * state: the built-in interrupt node returns the host's answer alone.
 */
@Component
public class MatchGraphFactory {

    private final TurnPlayer turnPlayer;
    private final SandboxRunner sandboxRunner;
    private final CheckpointStore checkpointStore;

    public MatchGraphFactory(TurnPlayer turnPlayer, SandboxRunner sandboxRunner, CheckpointStore checkpointStore) {
        this.turnPlayer = turnPlayer;
        this.sandboxRunner = sandboxRunner;
        this.checkpointStore = checkpointStore;
    }

    public Agent<MatchState, MatchState> create(MatchSetup setup) {
        var challenge = setup.challenge();

        var playTurn = step("playTurn", (state, context) -> turnPlayer.play(state, setup, context));
        var awaitApproval = hostGate("awaitApproval", Kind.APPROVAL, ApprovalDecision.class, MatchReferee::applyApproval);
        var runTests = step("runTests", (state, context) -> MatchReferee.applyTests(state,
                sandboxRunner.run(challenge.fileName(), state.lastTurn().code(), challenge.testFileName(),
                        challenge.testSuite())));
        var judge = step("judge", (state, context) -> MatchReferee.judge(state));
        var awaitVote = hostGate("awaitVote", Kind.VOTE, VoteDecision.class, MatchReferee::applyVote);
        var closeRound = step("closeRound",
                (state, context) -> MatchReferee.closeRound(state, challenge.sourceCode()));

        Graph<MatchState, MatchState> graph = Graph.builder()
                .inputType(MatchState.class)
                .outputType(MatchState.class)
                .build(g -> g.edge(g.start, playTurn)
                        .conditionalEdge(playTurn, awaitApproval, MatchGraphFactory::waitsForApproval)
                        .edge(playTurn, judge)
                        .conditionalEdge(awaitApproval, runTests,
                                state -> state.lastTurn().outcome() == TurnOutcome.APPROVED)
                        .edge(awaitApproval, judge)
                        .edge(runTests, judge)
                        .conditionalEdge(judge, playTurn, state -> state.roundStatus() == RoundStatus.PLAYING)
                        .conditionalEdge(judge, awaitVote, state -> state.roundStatus() == RoundStatus.NEEDS_VOTE)
                        .edge(judge, closeRound)
                        .edge(awaitVote, closeRound)
                        .conditionalEdge(closeRound, playTurn, state -> !state.matchOver())
                        .edge(closeRound, g.end));

        return GraphAgent.builder(graph).enable(new CheckpointFeature(checkpointStore)).build();
    }

    private static boolean waitsForApproval(MatchState state) {
        return state.mode() == Mode.REFACTOR_RELAY && state.lastTurn().outcome() == TurnOutcome.AWAITING_APPROVAL;
    }

    private static Node<MatchState, MatchState> step(String name,
            BiFunction<MatchState, ExecutionContext, MatchState> action) {
        return AgentNodes.builder(name).inputType(MatchState.class).outputType(MatchState.class).action(action).build();
    }

    private static <D> Node<MatchState, MatchState> hostGate(String name, Kind kind, Class<D> decisionType,
            BiFunction<MatchState, D, MatchState> apply) {
        ParameterizedTypeReference<D> resumeType = ParameterizedTypeReference.forType(decisionType);
        return step(name, (state, context) -> {
            D decision = context.consumeResumeValue(resumeType);
            if (decision == null) {
                var prompt = new HostPrompt(kind, state.roundNumber(), state.turns().size());
                throw new InteractionRequiredException(prompt, context.getRunId(), context.getPath() + name);
            }
            return apply.apply(state, decision);
        });
    }
}
