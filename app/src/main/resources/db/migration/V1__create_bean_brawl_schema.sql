CREATE TABLE challenge (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    slug           TEXT NOT NULL UNIQUE,
    mode           TEXT NOT NULL,
    title          TEXT NOT NULL,
    description    TEXT NOT NULL,
    difficulty     TEXT NOT NULL,
    file_name      TEXT NOT NULL,
    source_code    TEXT NOT NULL,
    test_file_name TEXT,
    test_suite     TEXT
);

CREATE TABLE match (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    mode         TEXT        NOT NULL,
    challenge_id UUID        NOT NULL REFERENCES challenge (id),
    red_model    TEXT        NOT NULL,
    blue_model   TEXT        NOT NULL,
    status       TEXT        NOT NULL,
    winner       TEXT,
    red_rounds   INT         NOT NULL DEFAULT 0,
    blue_rounds  INT         NOT NULL DEFAULT 0,
    total_tokens BIGINT      NOT NULL DEFAULT 0,
    cost_usd     NUMERIC(12, 6) NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ NOT NULL,
    revealed_at  TIMESTAMPTZ
);

CREATE TABLE round (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id    UUID NOT NULL REFERENCES match (id),
    number      INT  NOT NULL,
    first_side  TEXT NOT NULL,
    winner_side TEXT,
    decided_by  TEXT,
    UNIQUE (match_id, number)
);

CREATE TABLE turn (
    id            UUID PRIMARY KEY,
    round_id      UUID        NOT NULL REFERENCES round (id),
    match_id      UUID        NOT NULL REFERENCES match (id),
    round_number  INT         NOT NULL,
    number        INT         NOT NULL,
    side          TEXT        NOT NULL,
    model         TEXT        NOT NULL,
    content       TEXT        NOT NULL,
    diff          TEXT        NOT NULL,
    outcome       TEXT        NOT NULL,
    latency_ms    BIGINT      NOT NULL,
    input_tokens  INT         NOT NULL,
    output_tokens INT         NOT NULL,
    cost_usd      NUMERIC(12, 6) NOT NULL,
    tests_passed  INT,
    tests_total   INT,
    build_ok      BOOLEAN,
    created_at    TIMESTAMPTZ NOT NULL,
    UNIQUE (match_id, round_number, number)
);

CREATE TABLE vote (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    round_id            UUID        NOT NULL UNIQUE REFERENCES round (id),
    chosen_side         TEXT        NOT NULL,
    inaccurate_turn_ids TEXT        NOT NULL,
    cast_at             TIMESTAMPTZ NOT NULL
);

CREATE TABLE scoreboard_entry (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    contestant_id    TEXT           NOT NULL,
    mode             TEXT           NOT NULL,
    wins             INT            NOT NULL,
    losses           INT            NOT NULL,
    draws            INT            NOT NULL,
    rating           NUMERIC(8, 2)  NOT NULL,
    turns            INT            NOT NULL,
    total_latency_ms BIGINT         NOT NULL,
    total_cost_usd   NUMERIC(12, 6) NOT NULL,
    UNIQUE (contestant_id, mode)
);
