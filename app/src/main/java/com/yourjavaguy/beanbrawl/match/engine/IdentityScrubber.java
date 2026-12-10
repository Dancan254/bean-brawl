package com.yourjavaguy.beanbrawl.match.engine;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Removes self-identifying names from model output, so the corners stay blind until the reveal. */
public final class IdentityScrubber {

    public static final String MASK = "[redacted]";

    private static final List<String> VENDOR_NAMES = List.of("Claude", "Anthropic", "Kimi", "Moonshot", "DeepSeek",
            "Groq", "ChatGPT", "GPT", "OpenAI", "Llama", "Meta AI", "Gemini", "Qwen", "Mistral", "Grok");

    private final Pattern pattern;

    public IdentityScrubber(Collection<String> rosterNames) {
        var names = new LinkedHashSet<String>(VENDOR_NAMES);
        names.addAll(rosterNames);
        var alternatives = names.stream()
                .filter(name -> name.length() > 2)
                .sorted((left, right) -> right.length() - left.length())
                .map(Pattern::quote)
                .collect(Collectors.joining("|"));
        this.pattern = Pattern.compile("(?i)(?<![A-Za-z0-9_])(?:" + alternatives + ")(?![A-Za-z_])");
    }

    public String scrub(String text) {
        return pattern.matcher(text).replaceAll(MASK);
    }
}
