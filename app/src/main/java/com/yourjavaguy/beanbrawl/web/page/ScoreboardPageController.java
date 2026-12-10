package com.yourjavaguy.beanbrawl.web.page;

import java.util.Arrays;

import com.yourjavaguy.beanbrawl.game.Mode;
import com.yourjavaguy.beanbrawl.scoreboard.ScoreboardService;
import kotlin.Pair;
import org.jspecify.annotations.Nullable;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.View;

@Controller
class ScoreboardPageController {

    private final ScoreboardService scoreboardService;

    ScoreboardPageController(ScoreboardService scoreboardService) {
        this.scoreboardService = scoreboardService;
    }

    @GetMapping("/scoreboard")
    View scoreboard(@RequestParam(required = false) @Nullable Mode mode) {
        var modes = Arrays.stream(Mode.values()).map(option -> new Pair<>(option.name(), option.label())).toList();
        return ScoreboardPage.scoreboardView(scoreboardService.view(mode), modes);
    }
}
