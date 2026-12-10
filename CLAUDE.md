# Bean Brawl

Two models fight over Java/Spring challenges, blind, best of three. Spec: `Bean Brawl — PRD.pdf`.

## Stack (pinned in `gradle/libs.versions.toml`)

- Java 25 (backend), Kotlin 2.4.21 (pages and the arena island only)
- Spring Boot 4.2.0, Spring AI 2.1.0, Spring AI Agent 0.8.0 (graph, interrupts, checkpoints)
- UI: Compose HTML on Spring MVC via `spring-compose-html-webmvc`, a pinned snapshot of
  `sdeleuze/spring-compose-html` commit `441fda2` vendored in `third-party/maven`. Only the arena
  hydrates (Kotlin/Wasm, `ui-frontend`); every other page is server-rendered with no JS.
- Postgres 18 (Spring Data JDBC + Flyway), Testcontainers 2.x
- Gradle 9.8.2 Kotlin DSL. The local JDK may be newer: compilation targets `release = 25`.

## Modules

- `ui-shared`: `ArenaState` (kotlinx-serialization, shared by JVM and Wasm), the `Arena` composable, Java highlighter
- `ui-frontend`: Wasm entry point that hydrates the arena and follows the SSE stream
- `app`: Spring Boot app. Java under `src/main/java`, Kotlin pages under `src/main/kotlin/.../web/page`
- `sandbox`: the Docker image that compiles and tests model-written code (`beanbrawl-sandbox:1.0.0`)

## Rules specific to this project

- Model code never runs on the host JVM: only `SandboxRunner` runs it, in a throwaway container with
  no network, capped CPU/memory/pids, read-only root and a 60s timeout, and only after host approval.
- Model names never reach the browser before the reveal. Scrub through `IdentityScrubber`.
- API keys only come from environment variables; a contestant with no key is disabled, not an error.
- Page controllers return a Compose `View` or a redirect; API controllers return `ResponseEntity`.

## Commands

- `docker compose --profile build build sandbox`: build the sandbox image (needed by the relay and its tests)
- `./gradlew build`: everything, including integration tests (needs Docker)
- `./gradlew :app:bootTestRun`: run with Testcontainers Postgres and fake streaming models, no keys
- `./gradlew :app:bootRun`: run for real (Compose starts Postgres)
