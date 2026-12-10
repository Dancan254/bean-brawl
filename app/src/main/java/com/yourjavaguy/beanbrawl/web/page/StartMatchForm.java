package com.yourjavaguy.beanbrawl.web.page;

import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Mode;
import com.yourjavaguy.beanbrawl.match.CreateMatchCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record StartMatchForm(@NotNull Mode mode, @NotNull UUID challengeId, @NotBlank String fighterOne,
        @NotBlank String fighterTwo) {

    public CreateMatchCommand toCommand() {
        return new CreateMatchCommand(mode, challengeId, fighterOne, fighterTwo);
    }
}
