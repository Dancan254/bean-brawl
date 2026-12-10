package com.yourjavaguy.beanbrawl.web.page;

import java.util.UUID;

import com.yourjavaguy.beanbrawl.match.MatchService;
import com.yourjavaguy.beanbrawl.match.MatchViews;
import jakarta.validation.Valid;
import org.jspecify.annotations.Nullable;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.View;

/** Arena, vote and reveal screens. Host actions are plain form posts followed by a redirect. */
@Controller
@RequestMapping("/matches/{matchId}")
class MatchPageController {

    private final MatchService matchService;
    private final MatchViews matchViews;

    MatchPageController(MatchService matchService, MatchViews matchViews) {
        this.matchService = matchService;
        this.matchViews = matchViews;
    }

    @GetMapping
    View arena(@PathVariable UUID matchId, @RequestParam(required = false) @Nullable String intro,
            @RequestParam(required = false) @Nullable String notice) {
        return ArenaPage.arenaView(matchViews.arena(matchId), intro != null, notice);
    }

    @PostMapping("/turns/{turnId}/approval")
    String approve(@PathVariable UUID matchId, @PathVariable UUID turnId, @RequestParam boolean approved) {
        matchService.approve(matchId, turnId, approved);
        return "redirect:/matches/" + matchId + "?notice=" + (approved ? "approved" : "rejected");
    }

    @GetMapping("/vote")
    View vote(@PathVariable UUID matchId) {
        return VotePage.voteView(matchViews.vote(matchId));
    }

    @PostMapping("/rounds/{roundNumber}/vote")
    String castVote(@PathVariable UUID matchId, @PathVariable int roundNumber, @Valid @ModelAttribute VoteForm form) {
        matchService.vote(matchId, roundNumber, form.chosenSide(), form.inaccurateTurns());
        return "redirect:/matches/" + matchId + "?notice=voted";
    }

    @GetMapping("/reveal")
    View reveal(@PathVariable UUID matchId) {
        return RevealPage.revealView(matchViews.reveal(matchId));
    }

    @PostMapping("/reveal")
    String pullTheCurtain(@PathVariable UUID matchId) {
        matchService.reveal(matchId);
        return "redirect:/matches/" + matchId + "/reveal";
    }
}
