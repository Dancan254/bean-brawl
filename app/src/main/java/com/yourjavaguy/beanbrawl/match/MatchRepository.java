package com.yourjavaguy.beanbrawl.match;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Mode;

import org.springframework.data.jdbc.repository.query.Modifying;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;

public interface MatchRepository extends ListCrudRepository<Match, UUID> {

    List<Match> findTop8ByOrderByCreatedAtDesc();

    List<Match> findByStatus(MatchStatus status);

    List<Match> findByStatusAndMode(MatchStatus status, Mode mode);

    @Modifying
    @Query("UPDATE match SET status = :status WHERE id = :id")
    void updateStatus(UUID id, String status);

    /** Moves the match from one status to another, unless another request moved it first. */
    @Modifying
    @Query("UPDATE match SET status = :next WHERE id = :id AND status = :expected")
    boolean transition(UUID id, String expected, String next);

    @Modifying
    @Query("""
            UPDATE match SET red_rounds = :redRounds, blue_rounds = :blueRounds, total_tokens = :totalTokens,
                cost_usd = :costUsd, status = :status, winner = :winner
            WHERE id = :id AND status <> 'REVEALED'
            """)
    void updateProgress(UUID id, int redRounds, int blueRounds, long totalTokens, BigDecimal costUsd, String status,
            String winner);

    @Modifying
    @Query("UPDATE match SET status = 'REVEALED', revealed_at = :revealedAt WHERE id = :id AND status = 'FINISHED'")
    boolean reveal(UUID id, Instant revealedAt);
}
