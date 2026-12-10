package com.yourjavaguy.beanbrawl.sandbox;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.yourjavaguy.beanbrawl.config.BeanBrawlProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Component;

/**
 * Compiles model-written code and runs the challenge's JUnit suite in a throwaway Docker
 * container: no network, capped CPU and memory, read-only filesystem and a hard timeout.
 */
@Component
public class SandboxRunner {

    private static final Logger log = LoggerFactory.getLogger(SandboxRunner.class);
    private static final Pattern TESTS_FOUND = Pattern.compile("(\\d+) tests found");
    private static final Pattern TESTS_SUCCESSFUL = Pattern.compile("(\\d+) tests successful");

    private final BeanBrawlProperties.Sandbox settings;

    public SandboxRunner(BeanBrawlProperties properties) {
        this.settings = properties.sandbox();
    }

    public SandboxResult run(String fileName, String code, String testFileName, String testSuite) {
        var containerName = "beanbrawl-" + UUID.randomUUID();
        Path workDirectory = createWorkDirectory(fileName, code, testFileName, testSuite);
        try {
            return execute(containerName, workDirectory);
        } finally {
            deleteQuietly(workDirectory);
        }
    }

    private SandboxResult execute(String containerName, Path workDirectory) {
        Process process;
        try {
            process = new ProcessBuilder(command(containerName, workDirectory)).redirectErrorStream(true).start();
        } catch (IOException exception) {
            throw new SandboxUnavailableException("Docker is not available to run the sandbox", exception);
        }
        var output = new StringBuilder();
        var reader = Thread.ofVirtual().start(() -> readInto(process, output));
        try {
            if (!process.waitFor(settings.timeout().toMillis(), TimeUnit.MILLISECONDS)) {
                kill(containerName);
                process.destroyForcibly();
                return new SandboxResult(true, 0, 0, true, "Timed out after " + settings.timeout().toSeconds() + "s");
            }
            reader.join(TimeUnit.SECONDS.toMillis(5));
        } catch (InterruptedException exception) {
            kill(containerName);
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new SandboxUnavailableException("Sandbox run interrupted", exception);
        }
        return parse(output.toString());
    }

    static SandboxResult parse(String output) {
        if (!output.contains("BEANBRAWL_BUILD=ok")) {
            return new SandboxResult(false, 0, 0, false, output);
        }
        return new SandboxResult(true, count(TESTS_SUCCESSFUL, output), count(TESTS_FOUND, output), false, output);
    }

    private List<String> command(String containerName, Path workDirectory) {
        var command = new ArrayList<String>();
        command.addAll(List.of("docker", "run", "--rm", "--name", containerName));
        command.addAll(List.of("--network", "none", "--cpus", settings.cpus(), "--memory", settings.memory()));
        command.addAll(List.of("--pids-limit", "256", "--read-only", "--tmpfs", "/tmp:rw,exec,size=128m"));
        command.addAll(List.of("--cap-drop", "ALL", "--security-opt", "no-new-privileges"));
        command.addAll(List.of("-v", workDirectory.toAbsolutePath() + ":/work:ro", settings.image()));
        return command;
    }

    private Path createWorkDirectory(String fileName, String code, String testFileName, String testSuite) {
        try {
            var parent = Files.createDirectories(settings.workDirectory());
            var directory = Files.createTempDirectory(parent, "run-");
            // The container runs as an unprivileged user that must be able to read the sources
            Files.setPosixFilePermissions(directory, PosixFilePermissions.fromString("rwxr-xr-x"));
            write(directory.resolve(fileName), code);
            write(directory.resolve(testFileName), testSuite);
            return directory;
        } catch (IOException exception) {
            throw new SandboxUnavailableException("Cannot prepare the sandbox work directory", exception);
        }
    }

    private static void write(Path file, String content) throws IOException {
        Files.writeString(file, content, StandardCharsets.UTF_8);
        Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-r--r--"));
    }

    private static void readInto(Process process, StringBuilder output) {
        try {
            output.append(new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException exception) {
            log.warn("Could not read the sandbox output", exception);
        }
    }

    private static void kill(String containerName) {
        try {
            new ProcessBuilder("docker", "kill", containerName).start().waitFor(10, TimeUnit.SECONDS);
        } catch (IOException | InterruptedException exception) {
            log.warn("Could not kill sandbox container {}", containerName, exception);
        }
    }

    private static int count(Pattern pattern, String output) {
        var matcher = pattern.matcher(output);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
    }

    private static void deleteQuietly(Path directory) {
        try (Stream<Path> paths = Files.walk(directory)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (IOException exception) {
            log.warn("Could not delete sandbox work directory {}", directory, exception);
        }
    }
}
