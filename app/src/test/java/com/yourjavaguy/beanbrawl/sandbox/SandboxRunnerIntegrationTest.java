package com.yourjavaguy.beanbrawl.sandbox;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import com.yourjavaguy.beanbrawl.config.BeanBrawlProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the real sandbox image: build it first with docker compose --profile build build sandbox. */
class SandboxRunnerIntegrationTest {

    private static final String TEST = """
            import org.junit.jupiter.api.Test;
            import static org.junit.jupiter.api.Assertions.assertEquals;
            class AdderTest {
                @Test void adds() { assertEquals(4, new Adder().add(2, 2)); }
                @Test void addsNegatives() { assertEquals(-1, new Adder().add(1, -2)); }
            }
            """;

    private final SandboxRunner runner = new SandboxRunner(new BeanBrawlProperties(4000, 100_000, Path.of("build"),
            new BeanBrawlProperties.Sandbox("beanbrawl-sandbox:1.0.0", Duration.ofSeconds(60), "1", "512m",
                    Path.of("build/test-sandbox")),
            List.of()));

    @Test
    void should_report_all_tests_green_when_code_is_correct() {
        var result = runner.run("Adder.java", "class Adder { int add(int a, int b) { return a + b; } }", "AdderTest.java", TEST);

        assertThat(result.isGreen()).isTrue();
    }

    @Test
    void should_report_failed_tests_when_behaviour_changes() {
        var result = runner.run("Adder.java", "class Adder { int add(int a, int b) { return a * b; } }", "AdderTest.java", TEST);

        assertThat(result.testsPassed()).isEqualTo(1);
    }

    @Test
    void should_report_broken_build_when_code_does_not_compile() {
        var result = runner.run("Adder.java", "class Adder { int add(int a, int b) { return a + } }", "AdderTest.java", TEST);

        assertThat(result.buildOk()).isFalse();
    }

    @Test
    void should_block_network_access() {
        var code = """
                class Adder {
                    int add(int a, int b) {
                        try (var socket = new java.net.Socket("1.1.1.1", 80)) { return 0; }
                        catch (java.io.IOException offline) { return a + b; }
                    }
                }
                """;

        assertThat(runner.run("Adder.java", code, "AdderTest.java", TEST).isGreen()).isTrue();
    }
}
