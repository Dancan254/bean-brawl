package com.yourjavaguy.beanbrawl.contestant;

import org.jspecify.annotations.Nullable;

import org.springframework.ai.agent.Agent;

/** A model in the roster. Without an API key it has no agent and cannot be picked. */
public record Contestant(String id, String displayName, String model, Pricing pricing,
        @Nullable Agent<String, String> agent) {

    public boolean isEnabled() {
        return agent != null;
    }

    public Agent<String, String> requireAgent() {
        if (agent == null) {
            throw new ContestantUnavailableException(id);
        }
        return agent;
    }
}
