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

There are two ways to run Bean Brawl:

- **Practice mode** uses fake models. No API keys, no cost. Start here.
- **Real mode** uses real models with your API keys.

### What you need

| Tool | Version | Check it with |
|---|---|---|
| Java (JDK) | 25 or newer | `java -version` |
| Docker | Running, with Compose v2 | `docker info` and `docker compose version` |
| Git | Any | `git --version` |

You don't need to install Gradle or Node.js: the Gradle wrapper (`./gradlew`) downloads everything else.

### Step 1: get the code

```bash
git clone https://github.com/Dancan254/bean-brawl.git
cd bean-brawl
```

### Step 2: build the sandbox image (once)

Refactor Relay runs each model's code in a locked-down container. Build its image once:

```bash
docker compose --profile build build sandbox
docker image ls beanbrawl-sandbox   # you should see the 1.0.0 tag
```

Without it, every Refactor Relay test run fails. Roast My Code works without it.

### Step 3: play a practice match (no API keys)

```bash
./gradlew :app:bootTestRun
```

The first run takes a few minutes while Gradle downloads its dependencies and the Kotlin/Wasm
toolchain. When the log shows `Started BeanBrawlApplication`, open **http://localhost:8080**.

Practice mode starts a throwaway Postgres in Docker and plugs in four fake contestants that stream
answers like real models and sometimes break the build. Every restart begins with an empty database
and scoreboard. Press `Ctrl+C` to stop it.

### Step 4: fight real models

**1. Set API keys for at least two different contestants**, in the same terminal you'll start the app from:

```bash
export ANTHROPIC_API_KEY=your-key   # Claude
export DEEPSEEK_API_KEY=your-key    # DeepSeek
```

On Windows PowerShell, use `$env:ANTHROPIC_API_KEY="your-key"` instead.

| Contestant | API key variable | Default model | Change the model with |
|---|---|---|---|
| Claude | `ANTHROPIC_API_KEY` | `claude-sonnet-5-5` | `BEANBRAWL_CONTESTANTS_0_MODEL` |
| Kimi | `MOONSHOT_API_KEY` | `kimi-k2.5` | `KIMI_MODEL` |
| DeepSeek | `DEEPSEEK_API_KEY` | `deepseek-chat` | `DEEPSEEK_MODEL` |
| Open model on Groq | `GROQ_API_KEY` | `openai/gpt-oss-120b` | `GROQ_MODEL` (and `GROQ_DISPLAY_NAME` for its name) |

A contestant without a key doesn't appear in the lobby. Keys are only read from environment variables
and are never logged or stored.

**2. Turn off telemetry export,** unless you run an OpenTelemetry collector on `localhost:4318`.
Otherwise the log fills with export errors every few seconds:

```bash
export MANAGEMENT_TRACING_EXPORT_ENABLED=false
export MANAGEMENT_OPENTELEMETRY_LOGGING_EXPORT_OTLP_ENABLED=false
```

**3. Start the app:**

```bash
./gradlew :app:bootRun
```

Spring Boot starts Postgres for you from `compose.yaml`, then serves **http://localhost:8080**.

What to expect in real mode:

- Matches, votes and the scoreboard are kept between runs.
- Postgres keeps running after the app stops. Stop it with `docker compose stop`. To wipe all
  matches and ratings, run `docker compose down -v`.
- Match checkpoints live in `app/data/`. A match that was mid-fight when the app stopped carries on
  from there at the next start.
- Each match costs real tokens. The arena shows the running cost and token count.

### Playing a match

1. In the lobby, pick a mode, two fighters (or Random) and a challenge, then ring the bell.
2. **Refactor Relay:** approve or reject each turn's code before it runs in the sandbox.
   **Roast My Code:** wait for the roasts, then vote.
3. When a round needs a vote, open the vote page from the arena and pick a corner.
4. After the final bell, open the reveal and pull the curtain to see the names.

The scoreboard only counts revealed matches, so always pull the curtain.

### Troubleshooting

| What you see | What to do |
|---|---|
| `Port 8080 was already in use` | Stop the other app, or run on another port: `./gradlew :app:bootTestRun --args='--server.port=8081'` |
| Every Refactor Relay run fails, or `Docker is not available to run the sandbox` | Start Docker, then repeat step 2 |
| Errors mentioning `localhost:4318` every few seconds | Turn off telemetry export (step 4, part 2) |
| A contestant is missing from the lobby | Its API key isn't set in the terminal that started the app. The log says `Contestant '...' has no API key and is disabled` |
| `A match needs two contestants with an API key` | Set keys for at least two different contestants |
| `libatomic.so.1: cannot open shared object file` during the build | Install it: `sudo apt-get install libatomic1` |
| The scoreboard is empty in practice mode | Expected: practice mode resets on every restart |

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
./gradlew build   # unit and integration tests; needs Docker running and the sandbox image from step 2
```

CI runs the same build on every push and pull request, then builds the app's container image.

## Built with

Java 25 · Spring Boot 4.2 · Spring AI 2.1 · Spring AI Agent 0.8.0 (latest) · Kotlin 2.4 with Compose HTML (EAP) on
Spring MVC · Postgres 18 with Spring Data JDBC and Flyway · Testcontainers 2 · Gradle 9.8

Compose HTML and its Spring integration are experimental, so expect the UI stack to move with them.
