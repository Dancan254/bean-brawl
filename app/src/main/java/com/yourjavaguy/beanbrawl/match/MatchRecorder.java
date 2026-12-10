package com.yourjavaguy.beanbrawl.match;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Side;
import com.yourjavaguy.beanbrawl.game.Verdict;
import com.yourjavaguy.beanbrawl.match.engine.MatchSetup;
import com.yourjavaguy.beanbrawl.match.engine.MatchState;
import com.yourjavaguy.beanbrawl.match.engine.RoundResult;
import com.yourjavaguy.beanbrawl.match.engine.TurnRecord;
import org.jspecify.annotations.Nullable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writes the match state of each completed graph step to the database. Every write is an
 * upsert, so replaying a step after a crash leaves the same rows.
 */
@Service
public class MatchRecorder {

    private final MatchRepository matchRepository;
    private final RoundRepository roundRepository;
    private final TurnRepository turnRepository;

    public MatchRecorder(MatchRepository matchRepository, RoundRepository roundRepository,
            TurnRepository turnRepository) {
        this.matchRepository = matchRepository;
        this.roundRepository = roundRepository;
        this.turnRepository = turnRepository;
    }

    @Transactional
    public void record(MatchSetup setup, MatchState state, MatchStatus status) {
        for (RoundResult round : state.rounds()) {
            var roundId = roundRepository.upsert(setup.matchId(), round.number(), round.firstSide().name(),
                    round.winner().name(), round.decidedBy().name());
            saveTurns(setup, roundId, round.number(), round.turns());
        }
        boolean currentRoundOpen = state.rounds().stream().noneMatch(round -> round.number() == state.roundNumber());
        if (currentRoundOpen) {
            var roundId = roundRepository.upsert(setup.matchId(), state.roundNumber(), state.firstSide().name(),
                    null, null);
            saveTurns(setup, roundId, state.roundNumber(), state.turns());
        }
        Verdict winner = status == MatchStatus.FINISHED ? state.matchWinner() : null;
        matchRepository.updateProgress(setup.matchId(), state.roundsWonBy(Side.RED), state.roundsWonBy(Side.BLUE),
                state.tokensUsed(), money(state.costUsd()), status.name(), winner == null ? null : winner.name());
    }

    @Transactional
    public void markStatus(UUID matchId, MatchStatus status) {
        matchRepository.updateStatus(matchId, status.name());
    }

    private void saveTurns(MatchSetup setup, UUID roundId, int roundNumber, List<TurnRecord> turns) {
        for (TurnRecord turn : turns) {
            turnRepository.upsert(turn.id(), roundId, setup.matchId(), roundNumber, turn.number(), turn.side().name(),
                    setup.contestant(turn.side()).id(), turn.content(), turn.diff(), turn.outcome().name(),
                    turn.latencyMs(), turn.inputTokens(), turn.outputTokens(), money(turn.costUsd()),
                    turn.testsPassed(), turn.testsTotal(), turn.buildOk());
        }
    }

    private static BigDecimal money(@Nullable Double value) {
        return BigDecimal.valueOf(value == null ? 0 : value).setScale(6, RoundingMode.HALF_UP);
    }
}
