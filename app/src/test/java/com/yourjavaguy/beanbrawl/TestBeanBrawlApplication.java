package com.yourjavaguy.beanbrawl;

import com.yourjavaguy.beanbrawl.support.IntegrationTestContainers;
import com.yourjavaguy.beanbrawl.support.SparringContestants;

import org.springframework.boot.SpringApplication;

/**
 * Runs the whole app locally without API keys: Postgres in a container and sparring-partner
 * models that stream slowly and sometimes break the build. Start with ./gradlew :app:bootTestRun
 */
public class TestBeanBrawlApplication {

    public static void main(String[] args) {
        System.setProperty("spring.docker.compose.enabled", "false");
        System.setProperty("management.tracing.export.enabled", "false");
        System.setProperty("management.opentelemetry.logging.export.otlp.enabled", "false");
        System.setProperty("sparring.chunk-delay", "35ms");
        System.setProperty("sparring.breaks-on-turns", "4,5");
        for (String key : new String[] {"ANTHROPIC_API_KEY", "MOONSHOT_API_KEY", "DEEPSEEK_API_KEY", "GROQ_API_KEY"}) {
            System.setProperty(key, "sparring");
        }
        SpringApplication.from(BeanBrawlApplication::main)
                .with(IntegrationTestContainers.class, SparringContestants.class)
                .run(args);
    }
}
