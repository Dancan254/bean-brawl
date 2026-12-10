package com.yourjavaguy.beanbrawl.match;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jdbc.repository.query.Modifying;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;

public interface TurnRepository extends ListCrudRepository<Turn, UUID> {

    List<Turn> findByMatchIdOrderByRoundNumberAscNumberAsc(UUID matchId);

    List<Turn> findByRoundIdOrderByNumber(UUID roundId);

    @Modifying
    @Query("""
            INSERT INTO turn (id, round_id, match_id, round_number, number, side, model, content, diff, outcome,
                latency_ms, input_tokens, output_tokens, cost_usd, tests_passed, tests_total, build_ok, created_at)
            VALUES (:id, :roundId, :matchId, :roundNumber, :number, :side, :model, :content, :diff, :outcome,
                :latencyMs, :inputTokens, :outputTokens, :costUsd, :testsPassed, :testsTotal, :buildOk, now())
            ON CONFLICT (match_id, round_number, number)
            DO UPDATE SET outcome = EXCLUDED.outcome, tests_passed = EXCLUDED.tests_passed,
                tests_total = EXCLUDED.tests_total, build_ok = EXCLUDED.build_ok
            """)
    void upsert(UUID id, UUID roundId, UUID matchId, int roundNumber, int number, String side, String model,
            String content, String diff, String outcome, long latencyMs, int inputTokens, int outputTokens,
            BigDecimal costUsd, Integer testsPassed, Integer testsTotal, Boolean buildOk);
}
