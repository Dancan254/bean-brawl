package com.yourjavaguy.beanbrawl.web.api;

import java.util.List;

import com.yourjavaguy.beanbrawl.challenge.ChallengeService;
import com.yourjavaguy.beanbrawl.game.Mode;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ChallengeApiController {

    private final ChallengeService challengeService;

    ChallengeApiController(ChallengeService challengeService) {
        this.challengeService = challengeService;
    }

    @GetMapping("/api/challenges")
    ResponseEntity<List<ChallengeResponse>> list(@RequestParam Mode mode) {
        return ResponseEntity.ok(challengeService.listByMode(mode).stream().map(ChallengeResponse::from).toList());
    }
}
