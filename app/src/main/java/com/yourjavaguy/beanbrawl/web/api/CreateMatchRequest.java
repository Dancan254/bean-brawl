package com.yourjavaguy.beanbrawl.web.api;

import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Mode;
import com.yourjavaguy.beanbrawl.match.CreateMatchCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Fighters are contestant ids or "random". */
public record CreateMatchRequest(@NotNull Mode mode, @NotNull UUID challengeId, @NotBlank String fighterOne,
        @NotBlank String fighterTwo) {

    CreateMatchCommand toCommand() {
        return new CreateMatchCommand(mode, challengeId, fighterOne, fighterTwo);
    }
}
