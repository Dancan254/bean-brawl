package com.yourjavaguy.beanbrawl.match;

import java.util.UUID;

import org.springframework.data.repository.ListCrudRepository;

public interface VoteRepository extends ListCrudRepository<Vote, UUID> {

    boolean existsByRoundId(UUID roundId);
}
