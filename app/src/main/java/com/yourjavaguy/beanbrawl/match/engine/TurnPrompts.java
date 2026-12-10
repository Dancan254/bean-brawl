package com.yourjavaguy.beanbrawl.match.engine;

import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.yourjavaguy.beanbrawl.challenge.Challenge;
import com.yourjavaguy.beanbrawl.game.Side;
import org.jspecify.annotations.Nullable;

/** One prompt template per mode, identical for both corners (fairness). */
public final class TurnPrompts {

    private static final Pattern JAVA_BLOCK = Pattern.compile("```(?:java)?[ \\t]*\\R(.*?)```", Pattern.DOTALL);

    private static final String HOUSE_RULES = """
            You are a contestant in Bean Brawl, a blind contest between two anonymous AI models judged \
            live by an audience of Java developers. You are the %s corner.
            Never mention your name, your model, your vendor or who trained you. Do not guess who your opponent is.
            """;

    private TurnPrompts() {
    }

    public static String refactor(Challenge challenge, MatchState state, Side side) {
        var author = state.turns().stream().anyMatch(turn -> turn.outcome() == TurnOutcome.APPLIED)
                ? "your opponent's latest passing version"
                : "the original messy class";
        return HOUSE_RULES.formatted(side.label()) + """

                Game: Refactor Relay, round %d, turn %d of %d. You and your opponent take turns refactoring \
                the same Java file. The first side whose version breaks the build or the tests loses the round.

                Your job: make one meaningful improvement to the code below (%s), keeping its public API \
                and behaviour so the JUnit suite still passes. Do not change the class name or the file name.
                Returning the code unchanged forfeits your turn.

                Reply with the WHOLE file `%s` in a single ```java block, then one short sentence (at most 25 words) \
                describing your change. Nothing else.

                JUnit suite `%s` (you cannot change it):
                ```java
                %s
                ```

                Current version of `%s`:
                ```java
                %s
                ```
                """.formatted(state.roundNumber(), state.nextTurnNumber(), state.mode().turnCap(), author,
                challenge.fileName(), challenge.testFileName(), challenge.testSuite(), challenge.fileName(),
                state.currentCode());
    }

    public static String roast(Challenge challenge, MatchState state, Side side) {
        var previous = state.turns().stream()
                .map(turn -> "%s corner, turn %d:\n%s".formatted(turn.side().label(), turn.number(), turn.content()))
                .collect(Collectors.joining("\n\n"));
        return HOUSE_RULES.formatted(side.label()) + """

                Game: Roast My Code, round %d, turn %d of %d. Roast the Spring code below like a stand-up comic \
                who is also a senior Java engineer.
                Rules: name at least one REAL problem in the code (the host voids roasts that do not), keep it \
                under 120 words, be funny, and you may riff on your opponent's previous roast.

                Code `%s`:
                ```java
                %s
                ```

                Previous roasts this round:
                %s
                """.formatted(state.roundNumber(), state.nextTurnNumber(), state.mode().turnCap(),
                challenge.fileName(), challenge.sourceCode(), previous.isEmpty() ? "(none yet, you open)" : previous);
    }

    /** The code of a refactor reply: its first fenced block, or the whole reply when it is only code. */
    public static @Nullable String extractCode(String reply) {
        var matcher = JAVA_BLOCK.matcher(reply);
        if (matcher.find()) {
            return matcher.group(1).strip() + "\n";
        }
        var trimmed = reply.strip();
        return trimmed.contains("class ") ? trimmed + "\n" : null;
    }
}
