package com.yourjavaguy.beanbrawl.config;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import com.yourjavaguy.beanbrawl.contestant.Provider;
import org.jspecify.annotations.Nullable;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("beanbrawl")
public record BeanBrawlProperties(
        @DefaultValue("4000") int maxOutputTokensPerTurn,
        @DefaultValue("100000") long matchTokenBudget,
        Path checkpointDirectory,
        Sandbox sandbox,
        List<ContestantEntry> contestants) {

    public record Sandbox(String image, Duration timeout, String cpus, String memory, Path workDirectory) {
    }

    public record ContestantEntry(
            String id,
            String displayName,
            Provider provider,
            String model,
            @Nullable String baseUrl,
            @Nullable String apiKey,
            BigDecimal inputPricePerMillion,
            BigDecimal outputPricePerMillion) {

        public boolean hasApiKey() {
            return apiKey != null && !apiKey.isBlank();
        }

        @Override
        public String toString() {
            // Keeps the API key out of logs and error messages
            return "ContestantEntry[id=%s, provider=%s, model=%s, apiKey=%s]"
                    .formatted(id, provider, model, hasApiKey() ? "****" : "<none>");
        }
    }
}
