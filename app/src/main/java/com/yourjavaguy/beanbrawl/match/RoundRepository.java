package com.yourjavaguy.beanbrawl.match;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.transaction.annotation.Transactional;

public interface RoundRepository extends ListCrudRepository<Round, UUID> {

    List<Round> findByMatchIdOrderByNumber(UUID matchId);

    Optional<Round> findByMatchIdAndNumber(UUID matchId, int number);

    @Transactional
    @Query("""
            INSERT INTO round (match_id, number, first_side, winner_side, decided_by)
            VALUES (:matchId, :number, :firstSide, :winnerSide, :decidedBy)
            ON CONFLICT (match_id, number)
            DO UPDATE SET winner_side = EXCLUDED.winner_side, decided_by = EXCLUDED.decided_by
            RETURNING id
            """)
    UUID upsert(UUID matchId, int number, String firstSide, String winnerSide, String decidedBy);
}
