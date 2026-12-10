package com.yourjavaguy.beanbrawl.scoreboard;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

import com.yourjavaguy.beanbrawl.contestant.Contestant;
import com.yourjavaguy.beanbrawl.contestant.ContestantRoster;
import com.yourjavaguy.beanbrawl.game.Mode;
import com.yourjavaguy.beanbrawl.game.Side;
import com.yourjavaguy.beanbrawl.game.Verdict;
import com.yourjavaguy.beanbrawl.match.Match;
import com.yourjavaguy.beanbrawl.match.MatchRepository;
import com.yourjavaguy.beanbrawl.match.MatchStatus;
import com.yourjavaguy.beanbrawl.match.Turn;
import org.jspecify.annotations.Nullable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScoreboardService {

    private final ScoreboardRepository scoreboardRepository;
    private final MatchRepository matchRepository;
    private final ContestantRoster roster;

    public ScoreboardService(ScoreboardRepository scoreboardRepository, MatchRepository matchRepository,
            ContestantRoster roster) {
        this.scoreboardRepository = scoreboardRepository;
        this.matchRepository = matchRepository;
        this.roster = roster;
    }

    /** Books a revealed match in its mode and in the all-time table. */
    @Transactional
    public void recordMatch(Match match, List<Turn> turns) {
        var winner = match.winner() == null ? Verdict.DRAW : match.winner();
        for (String mode : List.of(match.mode().name(), ScoreboardEntry.ALL_MODES)) {
            var red = load(match.redModel(), mode);
            var blue = load(match.blueModel(), mode);
            double redScore = winner == Verdict.RED ? 1 : winner == Verdict.DRAW ? 0.5 : 0;
            double redRating = Elo.update(red.rating().doubleValue(), blue.rating().doubleValue(), redScore);
            double blueRating = Elo.update(blue.rating().doubleValue(), red.rating().doubleValue(), 1 - redScore);
            scoreboardRepository.save(book(red, redScore, redRating, turns, Side.RED));
            scoreboardRepository.save(book(blue, 1 - redScore, blueRating, turns, Side.BLUE));
        }
    }

    public ScoreboardView view(@Nullable Mode mode) {
        var key = mode == null ? ScoreboardEntry.ALL_MODES : mode.name();
        var entries = scoreboardRepository.findByMode(key);
        var ordered = roster.all().stream()
                .map(contestant -> entries.stream()
                        .filter(entry -> entry.contestantId().equals(contestant.id()))
                        .findFirst()
                        .orElse(ScoreboardEntry.fresh(contestant.id(), key)))
                .sorted(Comparator.comparing(ScoreboardEntry::rating).reversed()
                        .thenComparing(ScoreboardEntry::wins, Comparator.reverseOrder()))
                .toList();
        var rows = new java.util.ArrayList<ScoreboardView.Row>();
        for (int index = 0; index < ordered.size(); index++) {
            rows.add(row(index + 1, ordered.get(index)));
        }
        var revealed = mode == null
                ? matchRepository.findByStatus(MatchStatus.REVEALED)
                : matchRepository.findByStatusAndMode(MatchStatus.REVEALED, mode);
        var ids = rows.stream().map(ScoreboardView.Row::contestantId).toList();
        var grid = ids.stream().map(rowId -> ids.stream().map(columnId -> record(revealed, rowId, columnId)).toList())
                .toList();
        return new ScoreboardView(mode == null ? null : mode.name(), mode == null ? "All-time" : mode.label(),
                List.copyOf(rows), rows.stream().map(ScoreboardView.Row::name).toList(), grid);
    }

    private ScoreboardEntry load(String contestantId, String mode) {
        return scoreboardRepository.findByContestantIdAndMode(contestantId, mode)
                .orElse(ScoreboardEntry.fresh(contestantId, mode));
    }

    private static ScoreboardEntry book(ScoreboardEntry entry, double score, double rating, List<Turn> turns, Side side) {
        var played = turns.stream().filter(turn -> turn.side() == side).toList();
        long latency = played.stream().mapToLong(Turn::latencyMs).sum();
        var cost = played.stream().map(Turn::costUsd).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ScoreboardEntry(entry.id(), entry.contestantId(), entry.mode(),
                entry.wins() + (score == 1 ? 1 : 0),
                entry.losses() + (score == 0 ? 1 : 0),
                entry.draws() + (score == 0.5 ? 1 : 0),
                BigDecimal.valueOf(rating).setScale(2, RoundingMode.HALF_UP),
                entry.turns() + played.size(),
                entry.totalLatencyMs() + latency,
                entry.totalCostUsd().add(cost));
    }

    private ScoreboardView.Row row(int rank, ScoreboardEntry entry) {
        Contestant contestant = roster.require(entry.contestantId());
        int matches = entry.matches();
        int winRate = matches == 0 ? 0 : Math.round(100f * entry.wins() / matches);
        long averageLatency = entry.turns() == 0 ? 0 : entry.totalLatencyMs() / entry.turns();
        double averageCost = entry.turns() == 0 ? 0 : entry.totalCostUsd().doubleValue() / entry.turns();
        return new ScoreboardView.Row(rank, contestant.id(), contestant.displayName(), contestant.isEnabled(),
                entry.rating().intValue(), entry.wins(), entry.losses(), entry.draws(), winRate, averageLatency,
                averageCost);
    }

    /** Wins-losses-draws of the row contestant against the column one, or empty on the diagonal. */
    private static String record(List<Match> matches, String rowId, String columnId) {
        if (rowId.equals(columnId)) {
            return "";
        }
        int wins = 0;
        int losses = 0;
        int draws = 0;
        for (Match match : matches) {
            Side rowSide = rowId.equals(match.redModel()) ? Side.RED : rowId.equals(match.blueModel()) ? Side.BLUE : null;
            if (rowSide == null || !columnId.equals(match.model(rowSide.opponent()))) {
                continue;
            }
            var winner = match.winner();
            if (winner == null || winner == Verdict.DRAW) {
                draws++;
            } else if (winner.isWonBy(rowSide)) {
                wins++;
            } else {
                losses++;
            }
        }
        return wins + losses + draws == 0 ? "–" : wins + "-" + losses + "-" + draws;
    }
}
