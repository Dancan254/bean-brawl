package com.yourjavaguy.beanbrawl.web.api;

import java.net.URI;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.card.ResultCardRenderer;
import com.yourjavaguy.beanbrawl.match.MatchService;
import com.yourjavaguy.beanbrawl.match.MatchViews;
import com.yourjavaguy.beanbrawl.match.RevealView;
import com.yourjavaguy.beanbrawl.match.live.ArenaFeed;
import com.yourjavaguy.beanbrawl.ui.ArenaState;
import jakarta.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** The JSON API of the PRD. Model names never appear before the reveal. */
@RestController
@RequestMapping("/api/matches")
class MatchApiController {

    private final MatchService matchService;
    private final MatchViews matchViews;
    private final ArenaFeed arenaFeed;
    private final ResultCardRenderer cardRenderer;

    MatchApiController(MatchService matchService, MatchViews matchViews, ArenaFeed arenaFeed,
            ResultCardRenderer cardRenderer) {
        this.matchService = matchService;
        this.matchViews = matchViews;
        this.arenaFeed = arenaFeed;
        this.cardRenderer = cardRenderer;
    }

    @PostMapping
    ResponseEntity<MatchCreatedResponse> create(@Valid @RequestBody CreateMatchRequest request) {
        var id = matchService.create(request.toCommand());
        var body = new MatchCreatedResponse(id, "/matches/" + id, "/api/matches/" + id + "/stream");
        return ResponseEntity.created(URI.create("/api/matches/" + id)).body(body);
    }

    @GetMapping("/{matchId}")
    ResponseEntity<ArenaState> arena(@PathVariable UUID matchId) {
        return ResponseEntity.ok(matchViews.arena(matchId));
    }

    @GetMapping(path = "/{matchId}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    ResponseEntity<SseEmitter> stream(@PathVariable UUID matchId) {
        var persisted = matchViews.persistedArena(matchId);
        return ResponseEntity.ok(arenaFeed.subscribe(matchId, id -> persisted));
    }

    @PostMapping("/{matchId}/turns/{turnId}/approval")
    ResponseEntity<Void> approve(@PathVariable UUID matchId, @PathVariable UUID turnId,
            @Valid @RequestBody ApprovalRequest request) {
        matchService.approve(matchId, turnId, request.approved());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/{matchId}/rounds/{roundNumber}/vote")
    ResponseEntity<Void> vote(@PathVariable UUID matchId, @PathVariable int roundNumber,
            @Valid @RequestBody VoteRequest request) {
        matchService.vote(matchId, roundNumber, request.chosenSide(), request.inaccurateTurns());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/{matchId}/reveal")
    ResponseEntity<RevealView> reveal(@PathVariable UUID matchId) {
        matchService.reveal(matchId);
        return ResponseEntity.ok(matchViews.reveal(matchId));
    }

    @GetMapping(path = "/{matchId}/card.png", produces = MediaType.IMAGE_PNG_VALUE)
    ResponseEntity<byte[]> card(@PathVariable UUID matchId) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(cardRenderer.render(matchViews.reveal(matchId)));
    }
}
