package com.yourjavaguy.beanbrawl.match;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import com.yourjavaguy.beanbrawl.challenge.ChallengeService;
import com.yourjavaguy.beanbrawl.config.BeanBrawlProperties;
import com.yourjavaguy.beanbrawl.contestant.Contestant;
import com.yourjavaguy.beanbrawl.contestant.ContestantRoster;
import com.yourjavaguy.beanbrawl.contestant.ContestantUnavailableException;
import com.yourjavaguy.beanbrawl.game.Side;
import com.yourjavaguy.beanbrawl.match.engine.ApprovalDecision;
import com.yourjavaguy.beanbrawl.match.engine.MatchSetup;
import com.yourjavaguy.beanbrawl.match.engine.MatchState;
import com.yourjavaguy.beanbrawl.match.engine.TurnOutcome;
import com.yourjavaguy.beanbrawl.match.engine.VoteDecision;
import com.yourjavaguy.beanbrawl.scoreboard.ScoreboardService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The host's commands on a match. Reads live in {@link MatchViews}. */
@Service
public class MatchService {

    private final MatchRepository matchRepository;
    private final RoundRepository roundRepository;
    private final TurnRepository turnRepository;
    private final VoteRepository voteRepository;
    private final ChallengeService challengeService;
    private final ContestantRoster roster;
    private final MatchRunner runner;
    private final ScoreboardService scoreboardService;
    private final long tokenBudget;
    private final Clock clock = Clock.systemUTC();

    public MatchService(MatchRepository matchRepository, RoundRepository roundRepository,
            TurnRepository turnRepository, VoteRepository voteRepository, ChallengeService challengeService,
            ContestantRoster roster, MatchRunner runner, ScoreboardService scoreboardService,
            BeanBrawlProperties properties) {
        this.matchRepository = matchRepository;
        this.roundRepository = roundRepository;
        this.turnRepository = turnRepository;
        this.voteRepository = voteRepository;
        this.challengeService = challengeService;
        this.roster = roster;
        this.runner = runner;
        this.scoreboardService = scoreboardService;
        this.tokenBudget = properties.matchTokenBudget();
    }

    public UUID create(CreateMatchCommand command) {
        var challenge = challengeService.require(command.challengeId());
        if (challenge.mode() != command.mode()) {
            throw new InvalidMatchStateException("Challenge '%s' is not a %s challenge"
                    .formatted(challenge.title(), command.mode().label()));
        }
        var fighters = resolveFighters(command.fighterOne(), command.fighterTwo());
        Collections.shuffle(fighters, ThreadLocalRandom.current());
        var match = matchRepository.save(Match.create(command.mode(), challenge.id(), fighters.get(0).id(),
                fighters.get(1).id(), Instant.now(clock)));
        var setup = new MatchSetup(match.id(), challenge, fighters.get(0), fighters.get(1), tokenBudget);
        runner.start(setup, MatchState.start(match.id(), match.mode(), challenge.sourceCode()));
        return match.id();
    }

    public void approve(UUID matchId, UUID turnId, boolean approved) {
        var match = require(matchId);
        var turns = turnRepository.findByMatchIdOrderByRoundNumberAscNumberAsc(matchId);
        var pending = turns.isEmpty() ? null : turns.getLast();
        if (pending == null || !pending.id().equals(turnId) || pending.outcome() != TurnOutcome.AWAITING_APPROVAL) {
            throw new InvalidMatchStateException("Turn " + turnId + " is not waiting for approval");
        }
        moveToRunning(match, MatchStatus.AWAITING_APPROVAL);
        runner.resume(setup(match), new ApprovalDecision(approved));
    }

    @Transactional
    public void vote(UUID matchId, int roundNumber, Side chosenSide, List<UUID> inaccurateTurnIds) {
        var match = require(matchId);
        var round = roundRepository.findByMatchIdAndNumber(matchId, roundNumber)
                .orElseThrow(() -> new InvalidMatchStateException("Round " + roundNumber + " has not started"));
        if (match.status() != MatchStatus.AWAITING_VOTE || round.winnerSide() != null
                || voteRepository.existsByRoundId(round.id())) {
            throw new InvalidMatchStateException("Round " + roundNumber + " is not waiting for a vote");
        }
        var inaccurate = Set.copyOf(inaccurateTurnIds);
        var inaccurateNumbers = turnRepository.findByRoundIdOrderByNumber(round.id()).stream()
                .filter(turn -> inaccurate.contains(turn.id()))
                .map(Turn::number)
                .toList();
        var ids = inaccurateTurnIds.stream().map(UUID::toString).collect(Collectors.joining(","));
        voteRepository.save(new Vote(null, round.id(), chosenSide, ids, Instant.now(clock)));
        moveToRunning(match, MatchStatus.AWAITING_VOTE);
        runner.resume(setup(match), new VoteDecision(chosenSide, inaccurateNumbers));
    }

    /** Reveals the corners and books the result on the scoreboard, once. */
    @Transactional
    public void reveal(UUID matchId) {
        var match = require(matchId);
        if (match.status() == MatchStatus.REVEALED) {
            return;
        }
        if (!matchRepository.reveal(matchId, Instant.now(clock))) {
            throw new InvalidMatchStateException("The match is not finished yet");
        }
        scoreboardService.recordMatch(match, turnRepository.findByMatchIdOrderByRoundNumberAscNumberAsc(matchId));
    }

    /** Matches that were mid-run when the app stopped continue from their last checkpoint. */
    public int resumeInterruptedRuns() {
        var running = matchRepository.findByStatus(MatchStatus.RUNNING);
        for (Match match : running) {
            var setup = setup(match);
            runner.start(setup, MatchState.start(match.id(), match.mode(), setup.challenge().sourceCode()));
        }
        return running.size();
    }

    private void moveToRunning(Match match, MatchStatus expected) {
        if (!matchRepository.transition(match.id(), expected.name(), MatchStatus.RUNNING.name())) {
            throw new InvalidMatchStateException("The match is no longer waiting for the host");
        }
    }

    private MatchSetup setup(Match match) {
        var challenge = challengeService.require(match.challengeId());
        return new MatchSetup(match.id(), challenge, roster.require(match.redModel()), roster.require(match.blueModel()),
                tokenBudget);
    }

    private List<Contestant> resolveFighters(String fighterOne, String fighterTwo) {
        var enabled = roster.enabled();
        if (enabled.size() < 2) {
            throw new InvalidMatchStateException("A match needs two contestants with an API key");
        }
        var picked = new ArrayList<Contestant>();
        for (String pick : List.of(fighterOne, fighterTwo)) {
            if (CreateMatchCommand.RANDOM.equals(pick)) {
                continue;
            }
            var contestant = roster.require(pick);
            if (!contestant.isEnabled()) {
                throw new ContestantUnavailableException(pick);
            }
            picked.add(contestant);
        }
        if (picked.size() == 2 && picked.get(0).id().equals(picked.get(1).id())) {
            throw new InvalidMatchStateException("Pick two different contestants");
        }
        var pool = new ArrayList<>(enabled.stream().filter(contestant -> !picked.contains(contestant)).toList());
        Collections.shuffle(pool, ThreadLocalRandom.current());
        while (picked.size() < 2) {
            picked.add(pool.removeFirst());
        }
        return picked;
    }

    private Match require(UUID matchId) {
        return matchRepository.findById(matchId).orElseThrow(() -> new MatchNotFoundException(matchId));
    }
}
