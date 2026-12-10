package com.yourjavaguy.beanbrawl.match;

import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Mode;

/** Fighters are contestant ids, or {@link #RANDOM}. Corners are drawn at random either way. */
public record CreateMatchCommand(Mode mode, UUID challengeId, String fighterOne, String fighterTwo) {

    public static final String RANDOM = "random";
}
