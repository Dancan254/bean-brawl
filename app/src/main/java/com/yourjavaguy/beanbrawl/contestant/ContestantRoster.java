package com.yourjavaguy.beanbrawl.contestant;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.yourjavaguy.beanbrawl.config.BeanBrawlProperties;
import com.yourjavaguy.beanbrawl.config.BeanBrawlProperties.ContestantEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.chatclient.ChatClientAgent;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

@Component
public class ContestantRoster {

    private static final Logger log = LoggerFactory.getLogger(ContestantRoster.class);

    private final Map<String, Contestant> contestants = new LinkedHashMap<>();

    public ContestantRoster(BeanBrawlProperties properties, ChatModelFactory chatModelFactory) {
        for (ContestantEntry entry : properties.contestants()) {
            var pricing = new Pricing(entry.inputPricePerMillion(), entry.outputPricePerMillion());
            Agent<String, String> agent = entry.hasApiKey()
                    ? ChatClientAgent.of(ChatClient.create(chatModelFactory.create(entry, properties.maxOutputTokensPerTurn())))
                    : null;
            if (agent == null) {
                log.info("Contestant '{}' has no API key and is disabled", entry.id());
            }
            contestants.put(entry.id(), new Contestant(entry.id(), entry.displayName(), entry.model(), pricing, agent));
        }
    }

    public List<Contestant> all() {
        return List.copyOf(contestants.values());
    }

    public List<Contestant> enabled() {
        return contestants.values().stream().filter(Contestant::isEnabled).toList();
    }

    public Contestant require(String id) {
        var contestant = contestants.get(id);
        if (contestant == null) {
            throw new ContestantNotFoundException(id);
        }
        return contestant;
    }

    public String displayName(String id) {
        var contestant = contestants.get(id);
        return contestant == null ? id : contestant.displayName();
    }

    public List<String> identifyingNames() {
        return contestants.values().stream()
                .flatMap(contestant -> List.of(contestant.id(), contestant.displayName(), contestant.model()).stream())
                .toList();
    }
}
