package com.yourjavaguy.beanbrawl.match.engine;

import java.util.List;

import com.yourjavaguy.beanbrawl.game.Decision;
import com.yourjavaguy.beanbrawl.game.Side;
import com.yourjavaguy.beanbrawl.game.Verdict;

public record RoundResult(int number, Side firstSide, Verdict winner, Decision decidedBy, List<TurnRecord> turns) {
}
