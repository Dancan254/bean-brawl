package com.yourjavaguy.beanbrawl.scoreboard;

/** Standard Elo with a K-factor of 32. */
final class Elo {

    static final double K_FACTOR = 32;

    private Elo() {
    }

    /** The new rating of a player scoring {@code score} (1 win, 0.5 draw, 0 loss) against {@code opponent}. */
    static double update(double rating, double opponent, double score) {
        double expected = 1 / (1 + Math.pow(10, (opponent - rating) / 400));
        return rating + K_FACTOR * (score - expected);
    }
}
