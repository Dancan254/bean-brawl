package com.yourjavaguy.beanbrawl.contestant;

import com.yourjavaguy.beanbrawl.config.BeanBrawlProperties.ContestantEntry;

import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.deepseek.DeepSeekChatModel;
import org.springframework.ai.deepseek.DeepSeekChatOptions;
import org.springframework.ai.deepseek.api.DeepSeekApi;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Component;

/**
 * Builds one chat model per contestant by hand: the Spring AI starters auto-configure a
 * single model per provider, while the roster can hold several OpenAI-compatible ones.
 */
@Component
public class ChatModelFactory {

    public ChatModel create(ContestantEntry entry, int maxOutputTokens) {
        return switch (entry.provider()) {
            case ANTHROPIC -> anthropic(entry, maxOutputTokens);
            case DEEPSEEK -> deepSeek(entry, maxOutputTokens);
            case OPENAI_COMPATIBLE -> openAiCompatible(entry, maxOutputTokens);
        };
    }

    private ChatModel anthropic(ContestantEntry entry, int maxOutputTokens) {
        var options = AnthropicChatOptions.builder()
                .apiKey(entry.apiKey())
                .model(entry.model())
                .maxTokens(maxOutputTokens);
        if (entry.baseUrl() != null) {
            options.baseUrl(entry.baseUrl());
        }
        return AnthropicChatModel.builder().options(options.build()).build();
    }

    private ChatModel deepSeek(ContestantEntry entry, int maxOutputTokens) {
        var api = DeepSeekApi.builder().apiKey(entry.apiKey());
        if (entry.baseUrl() != null) {
            api.baseUrl(entry.baseUrl());
        }
        var options = DeepSeekChatOptions.builder().model(entry.model()).maxTokens(maxOutputTokens).build();
        return DeepSeekChatModel.builder().deepSeekApi(api.build()).options(options).build();
    }

    private ChatModel openAiCompatible(ContestantEntry entry, int maxOutputTokens) {
        var options = OpenAiChatOptions.builder()
                .apiKey(entry.apiKey())
                .baseUrl(entry.baseUrl())
                .model(entry.model())
                .maxTokens(maxOutputTokens)
                .streamUsage(true)
                .build();
        return OpenAiChatModel.builder().options(options).build();
    }
}
