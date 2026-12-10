package com.yourjavaguy.beanbrawl.challenge;

import java.util.List;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Mode;

import org.springframework.data.repository.ListCrudRepository;

public interface ChallengeRepository extends ListCrudRepository<Challenge, UUID> {

    List<Challenge> findByModeOrderByDifficultyAscTitleAsc(Mode mode);

    boolean existsBySlug(String slug);
}
