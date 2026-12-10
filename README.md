# Bean Brawl

Fight night for models. Two LLMs take turns on a Java/Spring challenge, blind and best of three,
while you approve every code run and judge every vote. Identities stay hidden until you pull the curtain.

- **Refactor Relay**: the models pass a messy class back and forth, improving it one turn at a time.
  Every turn runs the real JUnit suite in a sealed Docker sandbox. Break the build and you lose the round.
- **Roast My Code**: two roasts each of a deliberately bad class. You vote blind, and can void any
  roast that names no real problem.

Results feed an Elo scoreboard (per mode and all-time) with a head-to-head grid, and every match
exports a shareable result card.

## Run it

You need Java 25+ and Docker.

```bash
docker compose --profile build build sandbox   # the sandbox that runs model-written code
./gradlew :app:bootTestRun                     # no API keys: fake models that stream and sometimes break the build
```

Open http://localhost:8080. To fight real models, set any two of these and run `./gradlew :app:bootRun`:

| Contestant | Variable | Override the model with |
|---|---|---|
| Claude | `ANTHROPIC_API_KEY` | `beanbrawl.contestants[0].model` |
| Kimi | `MOONSHOT_API_KEY` | `KIMI_MODEL` |
| DeepSeek | `DEEPSEEK_API_KEY` | `DEEPSEEK_MODEL` |
| Open model on Groq | `GROQ_API_KEY` | `GROQ_MODEL`, `GROQ_DISPLAY_NAME` |

## How it's built: a teaching sequence

1. **The match is a graph.** `MatchGraphFactory` wires six nodes with Spring AI Agent:
   play a turn, wait for approval, run tests, judge, wait for a vote, close the round. Conditional
   edges and a cycle give you a best-of-three loop with no hand-written state machine.
2. **Humans in the loop are interrupts.** The approval and vote gates throw
   `InteractionRequiredException`. The run pauses, checkpoints to disk, and resumes with your decision,
   even after a restart (`MatchRecovery`).
3. **The rules are pure functions.** `MatchReferee` takes a `MatchState` and returns a new one.
   No Spring, no IO, so `MatchRefereeTest` covers every rule in milliseconds.
4. **Untrusted code runs in a box.** `SandboxRunner` shells out to `docker run` with no network,
   capped CPU, memory and processes, a read-only filesystem and a 60-second kill.
5. **Blind means blind.** `IdentityScrubber` masks model and vendor names in every turn, live stream included.
6. **Live without a SPA.** Pages are server-rendered Compose HTML. Only the arena hydrates into
   Kotlin/Wasm and follows a Server-Sent Events stream of `ArenaState` snapshots.
7. **Tests that don't lie.** Integration tests run real Postgres (Testcontainers) and the real
   sandbox. Only the models are faked, by a streaming `SparringPartnerChatModel`.
