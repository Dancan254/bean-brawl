package com.yourjavaguy.beanbrawl.match.engine;

import com.yourjavaguy.beanbrawl.game.Decision;
import com.yourjavaguy.beanbrawl.game.Verdict;

public record RoundVerdict(Verdict winner, Decision decidedBy) {
}
