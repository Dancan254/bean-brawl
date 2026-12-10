package com.yourjavaguy.beanbrawl.match;

import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Decision;
import com.yourjavaguy.beanbrawl.game.Side;
import com.yourjavaguy.beanbrawl.game.Verdict;
import org.jspecify.annotations.Nullable;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("round")
public record Round(
        @Id UUID id,
        UUID matchId,
        int number,
        Side firstSide,
        @Nullable Verdict winnerSide,
        @Nullable Decision decidedBy) {
}
