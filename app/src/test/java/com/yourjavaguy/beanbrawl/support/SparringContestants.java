package com.yourjavaguy.beanbrawl.support;

import java.time.Duration;
import java.util.Set;

import com.yourjavaguy.beanbrawl.config.BeanBrawlProperties.ContestantEntry;
import com.yourjavaguy.beanbrawl.contestant.ChatModelFactory;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Replaces every contestant's model with a sparring partner: no real API call, ever. */
@TestConfiguration(proxyBeanMethods = false)
public class SparringContestants {

    @Bean
    @Primary
    ChatModelFactory sparringChatModelFactory(@Value("${sparring.breaks-on-turns:}") Set<Integer> breaksOnTurns,
            @Value("${sparring.chunk-delay:0ms}") Duration chunkDelay) {
        return new ChatModelFactory() {
            @Override
            public ChatModel create(ContestantEntry entry, int maxOutputTokens) {
                return new SparringPartnerChatModel(breaksOnTurns::contains, chunkDelay);
            }
        };
    }
}
