[← Back to the README](../README.md)

# Running Bean Brawl

There are two ways to run Bean Brawl:

- **Practice mode** uses fake models. No API keys, no cost. Start here.
- **Real mode** uses real models with your API keys.

## What you need

| Tool | Version | Check it with |
|---|---|---|
| Java (JDK) | 25 or newer | `java -version` |
| Docker | Running, with Compose v2 | `docker info` and `docker compose version` |
| Git | Any | `git --version` |

You don't need to install Gradle or Node.js: the Gradle wrapper (`./gradlew`) downloads everything else.

## Step 1: get the code

```bash
git clone https://github.com/Dancan254/bean-brawl.git
cd bean-brawl
```

## Step 2: build the sandbox image (once)

Refactor Relay runs each model's code in a locked-down container. Build its image once:

```bash
docker compose --profile build build sandbox
docker image ls beanbrawl-sandbox   # you should see the 1.0.0 tag
```

Without it, every Refactor Relay test run fails. Roast My Code works without it.

## Step 3: play a practice match (no API keys)

```bash
./gradlew :app:bootTestRun
```

The first run takes a few minutes while Gradle downloads its dependencies and the Kotlin/Wasm
toolchain. When the log shows `Started BeanBrawlApplication`, open **http://localhost:8080**.

Practice mode starts a throwaway Postgres in Docker and plugs in four fake contestants that stream
answers like real models and sometimes break the build. Every restart begins with an empty database
and scoreboard. Press `Ctrl+C` to stop it.

## Step 4: fight real models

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

## Playing a match

1. In the lobby, pick a mode, two fighters (or Random) and a challenge, then ring the bell.
2. **Refactor Relay:** approve or reject each turn's code before it runs in the sandbox.
   **Roast My Code:** wait for the roasts, then vote.
3. When a round needs a vote, open the vote page from the arena and pick a corner.
4. After the final bell, open the reveal and pull the curtain to see the names.

The scoreboard only counts revealed matches, so always pull the curtain.

## Troubleshooting

| What you see | What to do |
|---|---|
| `Port 8080 was already in use` | Stop the other app, or run on another port: `./gradlew :app:bootTestRun --args='--server.port=8081'` |
| Every Refactor Relay run fails, or `Docker is not available to run the sandbox` | Start Docker, then repeat step 2 |
| Errors mentioning `localhost:4318` every few seconds | Turn off telemetry export (step 4, part 2) |
| A contestant is missing from the lobby | Its API key isn't set in the terminal that started the app. The log says `Contestant '...' has no API key and is disabled` |
| `A match needs two contestants with an API key` | Set keys for at least two different contestants |
| `libatomic.so.1: cannot open shared object file` during the build | Install it: `sudo apt-get install libatomic1` |
| The scoreboard is empty in practice mode | Expected: practice mode resets on every restart |
