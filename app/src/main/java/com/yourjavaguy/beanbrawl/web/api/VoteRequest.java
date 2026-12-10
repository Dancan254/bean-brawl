package com.yourjavaguy.beanbrawl.web.api;

import java.util.List;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Side;
import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.Nullable;

public record VoteRequest(@NotNull Side chosenSide, @Nullable List<UUID> inaccurateTurnIds) {

    List<UUID> inaccurateTurns() {
        return inaccurateTurnIds == null ? List.of() : inaccurateTurnIds;
    }
}
