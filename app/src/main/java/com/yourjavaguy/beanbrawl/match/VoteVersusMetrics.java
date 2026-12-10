package com.yourjavaguy.beanbrawl.match;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.yourjavaguy.beanbrawl.game.Decision;
import com.yourjavaguy.beanbrawl.game.Side;
import com.yourjavaguy.beanbrawl.game.Verdict;

/** Flags rounds where the vote winner lost on the hard numbers: the most shareable moments. */
final class VoteVersusMetrics {

    private static final double NOTABLE_RATIO = 1.5;

    private VoteVersusMetrics() {
    }

    static List<String> callouts(List<RevealView.RoundLine> rounds, List<Turn> turns, String redName, String blueName) {
        var callouts = new ArrayList<String>();
        for (RevealView.RoundLine round : rounds) {
            if (round.decidedBy() != Decision.VOTE || round.winner() == Verdict.DRAW) {
                continue;
            }
            var winner = round.winner() == Verdict.RED ? Side.RED : Side.BLUE;
            var winnerName = winner == Side.RED ? redName : blueName;
            var loserName = winner == Side.RED ? blueName : redName;
            var roundTurns = turns.stream().filter(turn -> turn.roundNumber() == round.number()).toList();
            double speed = ratio(average(roundTurns, winner.opponent(), true), average(roundTurns, winner, true));
            double price = ratio(average(roundTurns, winner.opponent(), false), average(roundTurns, winner, false));
            if (speed >= NOTABLE_RATIO) {
                callouts.add(String.format(Locale.US, "Round %d: %s won the vote, %s was %.1fx faster",
                        round.number(), winnerName, loserName, speed));
            }
            if (price >= NOTABLE_RATIO) {
                callouts.add(String.format(Locale.US, "Round %d: %s won the vote, %s was %.1fx cheaper",
                        round.number(), winnerName, loserName, price));
            }
        }
        return callouts;
    }

    /** How many times smaller the loser's value is than the winner's. */
    private static double ratio(double loser, double winner) {
        return loser <= 0 ? 0 : winner / loser;
    }

    private static double average(List<Turn> turns, Side side, boolean latency) {
        return turns.stream().filter(turn -> turn.side() == side)
                .mapToDouble(turn -> latency ? turn.latencyMs() : turn.costUsd().doubleValue())
                .average().orElse(0);
    }
}
