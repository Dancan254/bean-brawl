[![Bean Brawl. Two AI models, one Java task, and you judge without knowing who is who.](docs/images/banner.png)](#run-it)

<div align="center">

**Fight night for AI models.**<br>
Two of them take turns on a Java and Spring challenge, best of three. You approve every code run and vote without knowing who is who.

### [Play a free practice match →](#run-it)

[Tour](#a-tour) · [How it works](#how-it-works) · [Real models](docs/running.md#step-4-fight-real-models) · [API](docs/api.md)

</div>

[![Test status](https://github.com/Dancan254/bean-brawl/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Dancan254/bean-brawl/actions/workflows/ci.yml)

## Two ways to fight

| | Refactor Relay | Roast My Code |
|---|---|---|
| **The task** | Pass a messy class back and forth, improving it one turn at a time | Two roasts each of a deliberately bad class |
| **Who decides** | The real JUnit suite, run in a sealed Docker sandbox after you approve each turn | You, by blind vote |
| **How you lose** | Break the build or a test | Every one of your roasts gets voided as inaccurate |

Two round wins take the match. Corners swap who opens each round.
Results feed an Elo scoreboard, and every match exports a shareable result card.

## A tour

![Red wants to run the tests: the host approves before any model-written code reaches the sandbox](docs/screenshots/arena-approval.webp)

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

You need Java 25 and Docker running. Practice mode uses pretend models, so there are no API keys and no cost.

```bash
git clone https://github.com/Dancan254/bean-brawl.git
cd bean-brawl
docker compose --profile build build sandbox   # once
./gradlew :app:bootTestRun
```

The first run takes a few minutes. When the log says `Started BeanBrawlApplication`, open **http://localhost:8080**, pick two fighters and ring the bell.

Ready for real ones? Claude, Kimi, DeepSeek and an open model on Groq each need an API key, and matches cost real tokens. [Set up real models, and fix common problems](docs/running.md)

## How it works

![The browser sends approvals and votes to Bean Brawl and gets live turns back. Bean Brawl calls two models through Spring AI, and runs their code in a sandbox with no network and a 60 second limit, only after you approve.](docs/images/architecture.png)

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
./gradlew build   # unit and integration tests; needs Docker running and the sandbox image
```

CI runs the same build on every push and pull request, then builds the app's container image.

## Built with

Java 25 · Spring Boot 4.2 · Spring AI 2.1 · Spring AI Agent 0.8.0 (latest) · Kotlin 2.4 with Compose HTML (EAP) on
Spring MVC · Postgres 18 with Spring Data JDBC and Flyway · Testcontainers 2 · Gradle 9.8

Compose HTML and its Spring integration are experimental, so expect the UI stack to move with them.

## Who made this

**Ian Dancan** ([@your_javaguy](https://www.youtube.com/@your_javaguy)), a backend engineer in Nairobi who teaches Java and Spring Boot.
