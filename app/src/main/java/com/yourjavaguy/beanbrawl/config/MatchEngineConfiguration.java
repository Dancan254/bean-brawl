package com.yourjavaguy.beanbrawl.config;

import java.io.IOException;
import java.nio.file.Files;

import org.springframework.ai.agent.checkpoint.CheckpointStore;
import org.springframework.ai.agent.checkpoint.FileCheckpointStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class MatchEngineConfiguration {

    @Bean
    CheckpointStore checkpointStore(BeanBrawlProperties properties) throws IOException {
        var directory = Files.createDirectories(properties.checkpointDirectory());
        return new FileCheckpointStore(directory.toFile());
    }
}
