package com.yourjavaguy.beanbrawl.web.api;

import com.yourjavaguy.beanbrawl.game.Mode;
import com.yourjavaguy.beanbrawl.scoreboard.ScoreboardService;
import com.yourjavaguy.beanbrawl.scoreboard.ScoreboardView;
import org.jspecify.annotations.Nullable;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ScoreboardApiController {

    private final ScoreboardService scoreboardService;

    ScoreboardApiController(ScoreboardService scoreboardService) {
        this.scoreboardService = scoreboardService;
    }

    @GetMapping("/api/scoreboard")
    ResponseEntity<ScoreboardView> scoreboard(@RequestParam(required = false) @Nullable Mode mode) {
        return ResponseEntity.ok(scoreboardService.view(mode));
    }
}
