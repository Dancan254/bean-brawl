[← Back to the README](../README.md)

# API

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
