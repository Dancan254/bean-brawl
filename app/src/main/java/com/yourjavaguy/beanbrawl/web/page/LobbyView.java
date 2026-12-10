package com.yourjavaguy.beanbrawl.web.page;

import java.util.List;

import com.yourjavaguy.beanbrawl.match.MatchSummary;

public record LobbyView(List<ModeOption> modes, String selectedMode, List<FighterOption> fighters,
        List<ChallengeCard> challenges, List<MatchSummary> recent, int challengeCount, int matchesPlayed) {

    public boolean canStart() {
        return readyFighters() >= 2 && !challenges.isEmpty();
    }

    public long readyFighters() {
        return fighters.stream().filter(FighterOption::enabled).count();
    }

    public record ModeOption(String name, String label, String tagline, String glyph) {
    }

    public record FighterOption(String id, String name, boolean enabled) {
    }

    public record ChallengeCard(String id, String mode, String title, String description, int heat, String fileName) {
    }
}
