package com.yourjavaguy.beanbrawl.web.page;

import java.util.Arrays;

import com.yourjavaguy.beanbrawl.challenge.ChallengeService;
import com.yourjavaguy.beanbrawl.contestant.ContestantRoster;
import com.yourjavaguy.beanbrawl.game.Mode;
import com.yourjavaguy.beanbrawl.match.MatchService;
import com.yourjavaguy.beanbrawl.match.MatchViews;
import jakarta.validation.Valid;
import org.jspecify.annotations.Nullable;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.View;

/** Server-rendered pages return a Compose HTML view or a redirect, not a ResponseEntity. */
@Controller
class LobbyController {

    private final ChallengeService challengeService;
    private final ContestantRoster roster;
    private final MatchService matchService;
    private final MatchViews matchViews;

    LobbyController(ChallengeService challengeService, ContestantRoster roster, MatchService matchService,
            MatchViews matchViews) {
        this.challengeService = challengeService;
        this.roster = roster;
        this.matchService = matchService;
        this.matchViews = matchViews;
    }

    @GetMapping("/")
    View lobby(@RequestParam(required = false) @Nullable Mode mode) {
        var selected = mode == null ? Mode.REFACTOR_RELAY : mode;
        var modes = Arrays.stream(Mode.values())
                .map(option -> new LobbyView.ModeOption(option.name(), option.label(), option.tagline(),
                        option == Mode.REFACTOR_RELAY ? "{↻}" : "🔥"))
                .toList();
        var fighters = roster.all().stream()
                .map(contestant -> new LobbyView.FighterOption(contestant.id(), contestant.displayName(),
                        contestant.isEnabled()))
                .toList();
        var challenges = challengeService.listByMode(selected).stream()
                .map(challenge -> new LobbyView.ChallengeCard(challenge.id().toString(), challenge.mode().name(),
                        challenge.title(), challenge.description(), challenge.difficulty().heat(), challenge.fileName()))
                .toList();
        int challengeCount = Arrays.stream(Mode.values()).mapToInt(option -> challengeService.listByMode(option).size()).sum();
        var recent = matchViews.recent();
        return LobbyPage.lobbyView(new LobbyView(modes, selected.name(), fighters, challenges, recent, challengeCount,
                matchViews.matchCount()));
    }

    @PostMapping("/matches")
    String start(@Valid @ModelAttribute StartMatchForm form) {
        var matchId = matchService.create(form.toCommand());
        return "redirect:/matches/" + matchId + "?intro";
    }
}
