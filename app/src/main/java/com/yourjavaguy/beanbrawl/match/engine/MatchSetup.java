package com.yourjavaguy.beanbrawl.match.engine;

import java.util.UUID;

import com.yourjavaguy.beanbrawl.challenge.Challenge;
import com.yourjavaguy.beanbrawl.contestant.Contestant;
import com.yourjavaguy.beanbrawl.game.Side;

/** Everything fixed for the whole match: rebuilt from the database after a restart. */
public record MatchSetup(UUID matchId, Challenge challenge, Contestant red, Contestant blue, long tokenBudget) {

    public Contestant contestant(Side side) {
        return side == Side.RED ? red : blue;
    }
}
