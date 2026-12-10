package com.yourjavaguy.beanbrawl.challenge;

import java.util.List;
import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Mode;

import org.springframework.stereotype.Service;

@Service
public class ChallengeService {

    private final ChallengeRepository challengeRepository;

    public ChallengeService(ChallengeRepository challengeRepository) {
        this.challengeRepository = challengeRepository;
    }

    public List<Challenge> listByMode(Mode mode) {
        return challengeRepository.findByModeOrderByDifficultyAscTitleAsc(mode);
    }

    public Challenge require(UUID id) {
        return challengeRepository.findById(id).orElseThrow(() -> new ChallengeNotFoundException(id));
    }
}
