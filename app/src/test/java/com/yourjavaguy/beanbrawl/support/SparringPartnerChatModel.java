package com.yourjavaguy.beanbrawl.support;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.regex.Pattern;

import reactor.core.publisher.Flux;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;

/**
 * A test double that plays Bean Brawl from the prompt alone: it returns the current class with a
 * harmless change (or a broken one on chosen turns) for Refactor Relay, and a canned roast for
 * Roast My Code. Streams in small chunks, like a real model.
 */
public class SparringPartnerChatModel implements ChatModel {

    private static final Pattern JAVA_BLOCK = Pattern.compile("```java\\R(.*?)```", Pattern.DOTALL);
    private static final Pattern TURN = Pattern.compile("turn (\\d+) of");
    private static final Pattern CORNER = Pattern.compile("You are the (\\w+) corner");
    private static final List<String> ROASTS = List.of(
            "This class catches Exception and returns null, which is how you turn a payment failure into a mystery novel. Field injection too? Bold, for 2026.",
            "My opponent was kind. I will not be: that string-concatenated SQL is an open invitation to Little Bobby Tables, and the Optional.get() calls are just NullPointerException with extra steps.",
            "Calling a private @Transactional method from the same class: the proxy never sees it, so the transaction is pure decoration. Like a seatbelt drawn on with a marker.",
            "Thread.sleep in a retry loop that swallows InterruptedException. This code does not retry, it naps and lies about it.");

    private final IntPredicate breaksOnTurn;
    private final Duration chunkDelay;

    public SparringPartnerChatModel(IntPredicate breaksOnTurn, Duration chunkDelay) {
        this.breaksOnTurn = breaksOnTurn;
        this.chunkDelay = chunkDelay;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        var text = reply(prompt.getContents());
        return response(text, usage(prompt, text));
    }

    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        var text = reply(prompt.getContents());
        var chunks = new ArrayList<ChatResponse>();
        for (int start = 0; start < text.length(); start += 12) {
            boolean last = start + 12 >= text.length();
            chunks.add(response(text.substring(start, Math.min(text.length(), start + 12)), last ? usage(prompt, text) : null));
        }
        var flux = Flux.fromIterable(chunks);
        return chunkDelay.isZero() ? flux : flux.delayElements(chunkDelay);
    }

    @Override
    public ChatOptions getOptions() {
        return ChatOptions.builder().build();
    }

    private String reply(String prompt) {
        int turn = number(TURN, prompt);
        var corner = CORNER.matcher(prompt).find() ? CORNER.matcher(prompt).results().findFirst().orElseThrow().group(1) : "Red";
        if (prompt.contains("Game: Roast My Code")) {
            return ROASTS.get((turn - 1) % ROASTS.size());
        }
        var blocks = JAVA_BLOCK.matcher(prompt).results().toList();
        var current = blocks.getLast().group(1);
        var code = breaksOnTurn.test(turn)
                ? current.substring(0, current.lastIndexOf('}')) + "  // forgot the closing brace\n"
                : "// " + corner + " corner, turn " + turn + ": tidier names, same behaviour\n" + current;
        return "```java\n" + code + "```\nRenamed the cryptic locals and named the magic numbers.";
    }

    private static int number(Pattern pattern, String prompt) {
        var matcher = pattern.matcher(prompt);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : 1;
    }

    private static DefaultUsage usage(Prompt prompt, String text) {
        return new DefaultUsage(prompt.getContents().length() / 4, text.length() / 4);
    }

    private static ChatResponse response(String text, DefaultUsage usage) {
        var message = AssistantMessage.builder().content(text).properties(Map.of()).build();
        if (usage == null) {
            return new ChatResponse(List.of(new Generation(message)));
        }
        return new ChatResponse(List.of(new Generation(message)), ChatResponseMetadata.builder().usage(usage).build());
    }
}
