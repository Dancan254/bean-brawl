package com.yourjavaguy.beanbrawl.support;

import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "ANTHROPIC_API_KEY=sparring",
        "MOONSHOT_API_KEY=sparring",
        "beanbrawl.checkpoint-directory=build/test-checkpoints",
        "beanbrawl.sandbox.work-directory=build/test-sandbox",
        "sparring.breaks-on-turns=2",
        "management.tracing.export.enabled=false",
        "management.opentelemetry.logging.export.otlp.enabled=false"
})
@AutoConfigureRestTestClient
@Import({IntegrationTestContainers.class, SparringContestants.class})
public abstract class BaseIntegrationTest {
}
