package com.yourjavaguy.beanbrawl.match;

import java.time.Instant;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Side;
import org.jspecify.annotations.Nullable;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("vote")
public record Vote(@Id @Nullable UUID id, UUID roundId, Side chosenSide, String inaccurateTurnIds, Instant castAt) {

    public Vote withId(UUID newId) {
        return new Vote(newId, roundId, chosenSide, inaccurateTurnIds, castAt);
    }
}
