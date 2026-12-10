# Bean Brawl

**Fight night for models.** Two LLMs take turns on a Java/Spring challenge, blind and best of three.
You approve every code run and judge every vote, and nobody knows who is who until you pull the curtain.

Every match runs as an agent graph on the latest [Spring AI Agent](https://github.com/spring-projects-experimental/spring-ai-agent)
(0.8.0), with human-in-the-loop interrupts for your approvals and votes, and checkpoints so a match survives a restart.

[![ci](https://github.com/Dancan254/bean-brawl/actions/workflows/ci.yml/badge.svg)](https://github.com/Dancan254/bean-brawl/actions/workflows/ci.yml)
![Java 25](https://img.shields.io/badge/Java-25-f0196a)
![Spring Boot 4.2](https://img.shields.io/badge/Spring%20Boot-4.2-6db33f)
![Spring AI 2.1](https://img.shields.io/badge/Spring%20AI-2.1-6db33f)
![Spring AI Agent 0.8](https://img.shields.io/badge/Spring%20AI%20Agent-0.8.0-6db33f)
![Kotlin/Wasm](https://img.shields.io/badge/Kotlin%2FWasm-2.4-7f52ff)

![Red wants to run the tests: the host approves before any model-written code reaches the sandbox](docs/screenshots/arena-approval.webp)

## Two ways to fight

| | Refactor Relay | Roast My Code |
|---|---|---|
| **The task** | Pass a messy class back and forth, improving it one turn at a time | Two roasts each of a deliberately bad class |
| **Who decides** | The real JUnit suite, run in a sealed Docker sandbox after you approve each turn | You, by blind vote |
| **How you lose** | Break the build or a test | Every one of your roasts gets voided as inaccurate |

Two round wins take the match. Corners swap who opens each round.
Results feed an Elo scoreboard, and every match exports a shareable result card.

## A tour

| | |
|---|---|
| ![Lobby: pick the game, the fighters and the challenge](docs/screenshots/lobby.webp) | ![Walk-out: Red vs Blue before the first bell](docs/screenshots/walk-out.webp) |
| **Lobby.** Pick a mode, two fighters (or let the draw decide) and a challenge. | **Walk-out.** Red and Blue slam in. Names stay hidden. |
| ![Live roast: both corners stream their turns](docs/screenshots/arena-roast.webp) | ![Vote: pick the better corner, void any inaccurate roast](docs/screenshots/vote.webp) |
| **The arena.** Turns stream live, with a hype meter, cost and tokens. | **The vote.** Pick a corner and mark any roast that names no real problem. |
| ![Reveal: the names come out with the final score](docs/screenshots/reveal.webp) | ![Scoreboard: Elo, win rate, speed and cost per model](docs/screenshots/scoreboard.webp) |
| **The reveal.** The cards flip, the crowd roars, and a plot twist compares votes to cost. | **The scoreboard.** Elo per mode and all-time, plus a head-to-head grid. |

It works just as well on a phone: a bottom tab bar, swipeable corners and the approval as a bottom sheet.

![Bean Brawl on a phone: lobby, arena and scoreboard](docs/screenshots/phones.webp)

There's sound too, off until you switch it on in the top bar: a soundtrack that follows the fight, the bell,
the buzzer when a build breaks and a crowd that reacts. It's all generated in the browser, with no audio files.

## Run it

You need **Java 25+** and **Docker**.

```bash
docker compose --profile build build sandbox   # the image that runs model-written code
./gradlew :app:bootTestRun                     # fake models, no API keys needed
```

Open http://localhost:8080. `bootTestRun` starts Postgres with Testcontainers and plugs in sparring models
that stream like the real thing and sometimes break the build, so you can play a full match for free.

### Fight real models

Set the keys for any two contestants, then run `./gradlew :app:bootRun` (Docker Compose starts Postgres).
A contestant without a key is simply left off the card.

| Contestant | API key | Default model | Override with |
|---|---|---|---|
| Claude | `ANTHROPIC_API_KEY` | `claude-sonnet-5-5` | `beanbrawl.contestants[0].model` |
| Kimi | `MOONSHOT_API_KEY` | `kimi-k2.5` | `KIMI_MODEL` |
| DeepSeek | `DEEPSEEK_API_KEY` | `deepseek-chat` | `DEEPSEEK_MODEL` |
| Open model on Groq | `GROQ_API_KEY` | `openai/gpt-oss-120b` | `GROQ_MODEL`, `GROQ_DISPLAY_NAME` |

Keys are read from the environment only and never logged.

## How it works

```mermaid
flowchart LR
    Browser -- "pages (server-rendered)" --> App
    Browser -- "SSE: ArenaState" --> App
    App -- "Spring AI" --> Models["Claude · Kimi · DeepSeek · Groq"]
    App -- "docker run, after approval" --> Sandbox["Sandbox<br/>no network · 60s"]
    App --> Postgres[(Postgres)]
```

Read it as a teaching sequence, one idea per step:

1. **The match is a graph.** `MatchGraphFactory` wires six nodes with Spring AI Agent 0.8.0, its latest release: play a turn, wait for
   approval, run tests, judge, wait for a vote, close the round. Conditional edges and a cycle give a
   best-of-three loop with no hand-written state machine.
2. **Humans in the loop are interrupts.** The approval and vote gates throw `InteractionRequiredException`.
   The run pauses, checkpoints to disk, and resumes with your decision, even after a restart (`MatchRecovery`).
3. **The rules are pure functions.** `MatchReferee` takes a `MatchState` and returns a new one. There's no
   Spring and no IO, so `MatchRefereeTest` covers every rule in milliseconds.
4. **Untrusted code runs in a box.** `SandboxRunner` shells out to `docker run` with no network, capped CPU,
   memory and processes, a read-only filesystem and a 60-second kill. Nothing a model writes runs on the host JVM.
5. **Blind means blind.** `IdentityScrubber` masks model and vendor names in every turn, live stream included.
6. **Live without a SPA.** Pages are server-rendered [Compose HTML](https://spring.io/blog/2026/12/08/fullstack-rendering-with-spring-and-compose-html).
   Only the arena hydrates into Kotlin/Wasm, and it follows a Server-Sent Events stream of `ArenaState` snapshots.
7. **Tests that don't lie.** Integration tests run real Postgres (Testcontainers) and the real sandbox.
   Only the models are faked, by a streaming `SparringPartnerChatModel`.

## API

Everything the pages do is also a JSON API:

| Method | Path | What it does |
|---|---|---|
| `GET` | `/api/challenges?mode=` | List the challenges for a mode |
| `POST` | `/api/matches` | Start a match |
| `GET` | `/api/matches/{id}` | Read a match (names hidden until the reveal) |
| `GET` | `/api/matches/{id}/stream` | Follow it live (Server-Sent Events) |
| `POST` | `/api/matches/{id}/turns/{turnId}/approval` | Approve or reject a code run |
| `POST` | `/api/matches/{id}/rounds/{n}/vote` | Vote on a round |
| `POST` | `/api/matches/{id}/reveal` | Reveal the names |
| `GET` | `/api/matches/{id}/card.png` | Download the result card |
| `GET` | `/api/scoreboard` | Elo rankings and head-to-head |

Errors come back as RFC 9457 `ProblemDetail`.

## Project layout

```
app/          Spring Boot app: Java backend, Kotlin pages, static CSS/JS, Flyway migrations, challenges
ui-shared/    ArenaState and the Arena composable, shared by the server (JVM) and the browser (Wasm)
ui-frontend/  The Kotlin/Wasm entry point that hydrates the arena and follows the stream
sandbox/      The Docker image that compiles and tests model-written code
third-party/  A pinned build of spring-compose-html, which isn't published yet
```

The 10 seeded challenges live in `app/src/main/resources/challenges`: five refactors (an invoice calculator,
loyalty points, a report generator, shipping rates, user registration) and five roasts (field injection,
N+1 queries, `Optional` abuse, SQL concatenation, the `@Transactional` self-call trap).

## Tests

```bash
./gradlew build   # unit and integration tests, needs Docker and the sandbox image
```

CI runs the same build on every push and pull request, then builds the app's container image.

## Built with

Java 25 · Spring Boot 4.2 · Spring AI 2.1 · Spring AI Agent 0.8.0 (latest) · Kotlin 2.4 with Compose HTML (EAP) on
Spring MVC · Postgres 18 with Spring Data JDBC and Flyway · Testcontainers 2 · Gradle 9.8

Compose HTML and its Spring integration are experimental, so expect the UI stack to move with them.
