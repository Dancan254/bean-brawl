package com.yourjavaguy.beanbrawl.scoreboard;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.repository.ListCrudRepository;

public interface ScoreboardRepository extends ListCrudRepository<ScoreboardEntry, UUID> {

    List<ScoreboardEntry> findByMode(String mode);

    Optional<ScoreboardEntry> findByContestantIdAndMode(String contestantId, String mode);
}
