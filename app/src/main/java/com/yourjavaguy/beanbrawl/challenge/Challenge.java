package com.yourjavaguy.beanbrawl.challenge;

import java.util.UUID;

import com.yourjavaguy.beanbrawl.game.Mode;
import org.jspecify.annotations.Nullable;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("challenge")
public record Challenge(
        @Id @Nullable UUID id,
        String slug,
        Mode mode,
        String title,
        String description,
        Difficulty difficulty,
        String fileName,
        String sourceCode,
        @Nullable String testFileName,
        @Nullable String testSuite) {

    public Challenge withId(UUID id) {
        return new Challenge(id, slug, mode, title, description, difficulty, fileName, sourceCode, testFileName, testSuite);
    }
}
