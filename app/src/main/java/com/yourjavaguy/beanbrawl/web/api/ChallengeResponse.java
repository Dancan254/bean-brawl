package com.yourjavaguy.beanbrawl.web.api;

import java.util.UUID;

import com.yourjavaguy.beanbrawl.challenge.Challenge;
import com.yourjavaguy.beanbrawl.challenge.Difficulty;
import com.yourjavaguy.beanbrawl.game.Mode;

public record ChallengeResponse(UUID id, String slug, Mode mode, String title, String description,
        Difficulty difficulty, String fileName) {

    static ChallengeResponse from(Challenge challenge) {
        return new ChallengeResponse(challenge.id(), challenge.slug(), challenge.mode(), challenge.title(),
                challenge.description(), challenge.difficulty(), challenge.fileName());
    }
}
