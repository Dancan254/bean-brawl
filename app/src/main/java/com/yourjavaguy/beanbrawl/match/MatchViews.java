package com.yourjavaguy.beanbrawl.match;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.challenge.ChallengeService;
import com.yourjavaguy.beanbrawl.contestant.ContestantRoster;
import com.yourjavaguy.beanbrawl.game.Mode;
import com.yourjavaguy.beanbrawl.game.Side;
import com.yourjavaguy.beanbrawl.match.engine.TurnOutcome;
import com.yourjavaguy.beanbrawl.match.live.ArenaFeed;
import com.yourjavaguy.beanbrawl.match.live.ArenaStateAssembler;
import com.yourjavaguy.beanbrawl.ui.ArenaState;

import org.springframework.stereotype.Service;

/** Read models of a match. Model names appear only once the match is revealed. */
@Service
public class MatchViews {

    private final MatchRepository matchRepository;
    private final RoundRepository roundRepository;
    private final TurnRepository turnRepository;
    private final ChallengeService challengeService;
    private final ContestantRoster roster;
    private final ArenaFeed feed;
    private final ArenaStateAssembler assembler;

    public MatchViews(MatchRepository matchRepository, RoundRepository roundRepository, TurnRepository turnRepository,
            ChallengeService challengeService, ContestantRoster roster, ArenaFeed feed, ArenaStateAssembler assembler) {
        this.matchRepository = matchRepository;
        this.roundRepository = roundRepository;
        this.turnRepository = turnRepository;
        this.challengeService = challengeService;
        this.roster = roster;
        this.feed = feed;
        this.assembler = assembler;
    }

    public ArenaState arena(UUID matchId) {
        require(matchId);
        return feed.current(matchId, assembler::assemble);
    }

    /** The arena as persisted, without the turn being streamed: what a new feed channel starts from. */
    public ArenaState persistedArena(UUID matchId) {
        require(matchId);
        return assembler.assemble(matchId);
    }

    public VoteView vote(UUID matchId) {
        var match = require(matchId);
        var challenge = challengeService.require(match.challengeId());
        var rounds = roundRepository.findByMatchIdOrderByNumber(matchId);
        if (rounds.isEmpty()) {
            throw new InvalidMatchStateException("The match has no round yet");
        }
        var round = rounds.getLast();
        var turns = turnRepository.findByRoundIdOrderByNumber(round.id());
        boolean roast = match.mode() == Mode.ROAST_MY_CODE;
        return new VoteView(matchId, round.number(), match.mode().label(), challenge.title(), roast,
                match.status() == MatchStatus.AWAITING_VOTE,
                entries(turns, Side.RED, roast), entries(turns, Side.BLUE, roast));
    }

    public RevealView reveal(UUID matchId) {
        var match = require(matchId);
        var challenge = challengeService.require(match.challengeId());
        var turns = turnRepository.findByMatchIdOrderByRoundNumberAscNumberAsc(matchId);
        boolean revealed = match.status() == MatchStatus.REVEALED;
        var red = corner(turns, Side.RED, revealed ? roster.displayName(match.redModel()) : null);
        var blue = corner(turns, Side.BLUE, revealed ? roster.displayName(match.blueModel()) : null);
        var rounds = roundRepository.findByMatchIdOrderByNumber(matchId).stream()
                .filter(round -> round.winnerSide() != null)
                .map(round -> new RevealView.RoundLine(round.number(), round.winnerSide(), round.decidedBy()))
                .toList();
        var callouts = revealed ? VoteVersusMetrics.callouts(rounds, turns, red.name(), blue.name()) : List.<String>of();
        return new RevealView(matchId, match.status(), match.mode().label(), challenge.title(), red, blue,
                match.winner(), match.redRounds(), match.blueRounds(), rounds, callouts,
                match.costUsd().doubleValue(), match.totalTokens());
    }

    public List<MatchSummary> recent() {
        return matchRepository.findTop8ByOrderByCreatedAtDesc().stream()
                .map(match -> new MatchSummary(match.id(), match.mode().label(),
                        challengeService.require(match.challengeId()).title(), match.status(),
                        match.redRounds(), match.blueRounds(), billing(match)))
                .toList();
    }

    public int matchCount() {
        return (int) matchRepository.count();
    }

    private Match require(UUID matchId) {
        return matchRepository.findById(matchId).orElseThrow(() -> new MatchNotFoundException(matchId));
    }

    private String billing(Match match) {
        if (match.status() != MatchStatus.REVEALED) {
            return "Red vs Blue";
        }
        var red = roster.displayName(match.redModel());
        var blue = roster.displayName(match.blueModel());
        return switch (Objects.requireNonNull(match.winner())) {
            case RED -> red + " def. " + blue;
            case BLUE -> blue + " def. " + red;
            case DRAW -> red + " drew " + blue;
        };
    }

    private static List<VoteView.Entry> entries(List<Turn> turns, Side side, boolean roast) {
        var bySide = turns.stream().filter(turn -> turn.side() == side).toList();
        var shown = roast || bySide.isEmpty() ? bySide : List.of(bySide.getLast());
        return shown.stream()
                .map(turn -> new VoteView.Entry(turn.id(), turn.number(), turn.content(), turn.outcome().name(),
                        turn.latencyMs(), turn.costUsd().doubleValue(), turn.testsPassed(), turn.testsTotal(),
                        turn.linesAdded(), turn.linesRemoved()))
                .toList();
    }

    private static RevealView.Corner corner(List<Turn> turns, Side side, String name) {
        var bySide = turns.stream().filter(turn -> turn.side() == side).toList();
        long averageLatency = (long) bySide.stream().mapToLong(Turn::latencyMs).average().orElse(0);
        double cost = bySide.stream().mapToDouble(turn -> turn.costUsd().doubleValue()).sum();
        long tokens = bySide.stream().mapToLong(turn -> turn.inputTokens() + turn.outputTokens()).sum();
        int green = (int) bySide.stream().filter(turn -> turn.outcome() == TurnOutcome.APPLIED).count();
        return new RevealView.Corner(name, bySide.size(), averageLatency, cost, tokens, green);
    }
}
