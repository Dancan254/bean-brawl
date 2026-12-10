package com.yourjavaguy.beanbrawl.scoreboard;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class EloTest {

    @Test
    void should_move_sixteen_points_when_equal_ratings_play() {
        assertThat(Elo.update(1500, 1500, 1)).isCloseTo(1516, within(0.001));
    }

    @Test
    void should_gain_little_when_favourite_wins() {
        assertThat(Elo.update(1800, 1400, 1) - 1800).isLessThan(4);
    }

    @Test
    void should_not_move_when_equal_ratings_draw() {
        assertThat(Elo.update(1500, 1500, 0.5)).isCloseTo(1500, within(0.001));
    }
}
