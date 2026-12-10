package com.yourjavaguy.beanbrawl.match.engine;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IdentityScrubberTest {

    private final IdentityScrubber scrubber = new IdentityScrubber(List.of("kimi", "kimi-k2.5", "GPT-OSS 120B on Groq"));

    @Test
    void should_mask_self_identification() {
        assertThat(scrubber.scrub("As Claude, I'd say. I'm Kimi! As DeepSeek I disagree."))
                .isEqualTo("As [redacted], I'd say. I'm [redacted]! As [redacted] I disagree.");
    }

    @Test
    void should_mask_configured_model_names() {
        assertThat(scrubber.scrub("Powered by kimi-k2.5")).isEqualTo("Powered by [redacted]");
    }

    @Test
    void should_leave_unrelated_words_alone() {
        assertThat(scrubber.scrub("Refactored the groupBy and kept the API")).isEqualTo("Refactored the groupBy and kept the API");
    }
}
