package com.yourjavaguy.beanbrawl.match.live;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.challenge.Challenge;
import com.yourjavaguy.beanbrawl.challenge.ChallengeService;
import com.yourjavaguy.beanbrawl.game.Side;
import com.yourjavaguy.beanbrawl.match.Match;
import com.yourjavaguy.beanbrawl.match.MatchNotFoundException;
import com.yourjavaguy.beanbrawl.match.MatchRepository;
import com.yourjavaguy.beanbrawl.match.MatchStatus;
import com.yourjavaguy.beanbrawl.match.Round;
import com.yourjavaguy.beanbrawl.match.RoundRepository;
import com.yourjavaguy.beanbrawl.match.Turn;
import com.yourjavaguy.beanbrawl.match.TurnRepository;
import com.yourjavaguy.beanbrawl.match.engine.MatchState;
import com.yourjavaguy.beanbrawl.match.engine.TurnOutcome;
import com.yourjavaguy.beanbrawl.ui.ArenaRound;
import com.yourjavaguy.beanbrawl.ui.ArenaState;
import com.yourjavaguy.beanbrawl.ui.ArenaTurn;

import org.springframework.stereotype.Service;

/** Builds the blind arena view of a match from the database: sides only, never model names. */
@Service
public class ArenaStateAssembler {

    private final MatchRepository matchRepository;
    private final RoundRepository roundRepository;
    private final TurnRepository turnRepository;
    private final ChallengeService challengeService;

    public ArenaStateAssembler(MatchRepository matchRepository, RoundRepository roundRepository,
            TurnRepository turnRepository, ChallengeService challengeService) {
        this.matchRepository = matchRepository;
        this.roundRepository = roundRepository;
        this.turnRepository = turnRepository;
        this.challengeService = challengeService;
    }

    public ArenaState assemble(UUID matchId) {
        var match = matchRepository.findById(matchId).orElseThrow(() -> new MatchNotFoundException(matchId));
        var challenge = challengeService.require(match.challengeId());
        var rounds = roundRepository.findByMatchIdOrderByNumber(matchId);
        var current = rounds.stream().max(Comparator.comparingInt(Round::number)).orElse(null);
        var turns = turnRepository.findByMatchIdOrderByRoundNumberAscNumberAsc(matchId).stream()
                .filter(turn -> current != null && turn.roundNumber() == current.number())
                .toList();
        var finished = rounds.stream().filter(round -> round.winnerSide() != null)
                .map(round -> new ArenaRound(round.number(), round.winnerSide().name(), round.decidedBy().name()))
                .toList();
        var pendingApproval = match.status() == MatchStatus.AWAITING_APPROVAL && !turns.isEmpty()
                && turns.getLast().outcome() == TurnOutcome.AWAITING_APPROVAL ? turns.getLast().id().toString() : null;
        return new ArenaState(
                matchId.toString(),
                match.mode().name(),
                match.mode().label(),
                challenge.title(),
                challenge.fileName(),
                match.status().name(),
                current == null ? 1 : current.number(),
                MatchState.MAX_ROUNDS,
                match.mode().turnCap(),
                current == null ? Side.RED.name() : current.firstSide().name(),
                match.redRounds(),
                match.blueRounds(),
                finished,
                turns.stream().map(ArenaStateAssembler::toArenaTurn).toList(),
                pendingApproval,
                match.costUsd().doubleValue(),
                match.totalTokens(),
                headline(match, challenge, turns, finished));
    }

    private static ArenaTurn toArenaTurn(Turn turn) {
        return new ArenaTurn(turn.id().toString(), turn.number(), turn.side().name(), turn.content(), false,
                turn.createdAt().toEpochMilli(), turn.latencyMs(), turn.inputTokens(), turn.outputTokens(),
                turn.costUsd().doubleValue(), turn.testsPassed(), turn.testsTotal(), turn.outcome().name(),
                turn.linesAdded(), turn.linesRemoved());
    }

    private static String headline(Match match, Challenge challenge, List<Turn> turns, List<ArenaRound> finished) {
        return switch (match.status()) {
            case AWAITING_APPROVAL -> "%s wants to run the tests".formatted(turns.getLast().side().label());
            case AWAITING_VOTE -> "The judge decides";
            case FINISHED -> "Final bell";
            case REVEALED -> "Identities revealed";
            case FAILED -> "The match stopped: check the logs, then reload to resume";
            case RUNNING -> runningHeadline(challenge, turns, finished);
        };
    }

    private static String runningHeadline(Challenge challenge, List<Turn> turns, List<ArenaRound> finished) {
        if (turns.isEmpty()) {
            return finished.isEmpty() ? challenge.description() : "Corners swap: new round";
        }
        var last = turns.getLast();
        return switch (last.outcome()) {
            case BROKE_BUILD -> "%s broke the build".formatted(last.side().label());
            case BROKE_TESTS -> "%s broke the tests".formatted(last.side().label());
            case APPROVED -> "Running %s's code in the sandbox".formatted(last.side().label());
            case APPLIED -> "%s stays green".formatted(last.side().label());
            case FORFEIT_EMPTY, FORFEIT_ERROR, REJECTED -> "%s forfeits the turn".formatted(last.side().label());
            default -> "%s is on the mic".formatted(last.side().opponent().label());
        };
    }
}
