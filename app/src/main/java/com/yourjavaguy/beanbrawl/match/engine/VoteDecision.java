package com.yourjavaguy.beanbrawl.match.engine;

import java.util.List;

import com.yourjavaguy.beanbrawl.game.Side;

/** The host's blind vote for a round, with the turns marked inaccurate. */
public record VoteDecision(Side chosenSide, List<Integer> inaccurateTurnNumbers) {
}
