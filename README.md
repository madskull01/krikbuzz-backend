# Krikbuzz Live backend

Single-module Spring Boot 3.5 / Java 21 REST and WebSocket backend using Maven,
MySQL 8, Spring Data JPA, Spring Security, JWT, Flyway, Validation and Actuator.
The base package is `com.krikbuzz`; controllers delegate business operations
to constructor-injected services.

## Run locally

Requirements: Java 21+, MySQL 8, and the Maven wrapper.

1. Make a MySQL 8 database and local application user. For an existing
   server, run this once using an administrator account:

   ```powershell
   mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS krikbuzz_live; CREATE USER IF NOT EXISTS 'krikbuzz'@'localhost' IDENTIFIED BY 'krikbuzz-local'; GRANT ALL PRIVILEGES ON krikbuzz_live.* TO 'krikbuzz'@'localhost';"
   ```

   Or use `docker compose up -d mysql` if port 3306 is available.

2. Edit the backend `.env` file if your MySQL account differs from the local
   defaults, then start the development profile:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   Spring loads `.env` only in the `dev` profile; `.gitignore` excludes it.
   The JWT secret and expiration in `.env` are development-only. Gemini
   is optional; without a key, Ask Match uses its local classifier and
   commentary uses factual fallback lines. The backend does not yet connect to
   Redis. Never use development defaults in production or commit real secrets.

3. Verify health:

   ```powershell
   Invoke-RestMethod http://localhost:8080/actuator/health
   ```

Flyway applies versioned schema migrations on startup. Hibernate is configured
with `ddl-auto=validate`; it never creates or updates application schemas in
development or production. SQL statements and bind values are logged only in
the `dev` profile. The `prod` profile requires database, JWT, Gemini and Redis
environment variables and suppresses SQL logging. Activate it with
`$env:SPRING_PROFILES_ACTIVE = "prod"`. Production also requires
`GEMINI_API_KEY`, `REDIS_HOST`, and `REDIS_PORT`. The isolated `test` profile
uses an in-memory H2 database and does not run MySQL migrations.

## Persistence model

The requested domain concepts extend the existing API-backed entities:
`AppUser` represents a user, `MatchEntity` stores match identity and the current
score snapshot, and `BallEvent` stores sequenced ball data. `Prediction` and
`ChatMessage` include their prediction/moderation fields, and `Commentary`
stores per-ball commentary. Entity relationships are excluded from JSON
serialization, and `AppUser.passwordHash` is ignored. The additive
`V2__extend_match_entities.sql` migration preserves existing records and adds
the new fields, indexes, constraints, and commentary table.

## Authentication and authorization

- `POST /api/auth/signup` accepts `{ "name", "email", "password" }`; public
  registration creates a `FAN` account.
- `POST /api/auth/login` accepts `{ "email", "password" }`.
- Both return `{ "token", "user": { "id", "name", "email", "role" } }`.
- Send JWTs using `Authorization: Bearer <token>`. Passwords are BCrypt hashed.
- The API is stateless. `/api/health` and the match GET endpoints are public;
  prediction, chat, and ask POST endpoints require the `FAN` role. Match
  simulation and `/api/admin/**` require `ADMIN`. Unlisted routes are denied.
- Admin authority is never user-selectable at signup. Set both `ADMIN_EMAIL`
  and `ADMIN_PASSWORD` in the backend `.env` to create an admin at startup.
  If that email already exists, startup promotes the account without changing
  its password. If both settings are empty, no admin is provisioned; setting
  only one is a startup configuration error. Keep these credentials private.
  The JWT filter loads the current role from the database on each authenticated
  request, so role changes take effect without waiting for token expiration.

## Match API

- `GET /api/matches`
- `GET /api/matches/{matchId}`
- `GET /api/matches/{matchId}/balls?since=100&limit=500` returns up to 500
  balls in ascending sequence order, with each sequence strictly greater than
  `since`. `limit` can be between 1 and 1000; the response is `{ "balls": [...] }`.
- Connect to `/ws?matchId=demo&since=100` for native Spring WebSocket updates.
  The server replays newer persisted events in sequence order before delivering
  live events. Ball messages include `type`, `seq`, `matchId`, `runs`, `wicket`,
  and `commentary`.
- `GET /api/matches/{matchId}/leaderboard`
- `POST /api/matches/{matchId}/predictions` (FAN; accepts
  `{ "innings": 1, "over": 0, "bucket": "6-10" }`). Over numbers are
  zero-based; predictions lock as soon as the over starts. Correct buckets
  score 10 points and adjacent buckets score 3.
- `POST /api/matches/{matchId}/chat` (FAN; accepts `{ "text": "..." }`).
  Chat is limited to five messages per account per match in any ten-second
  window; messages rejected by moderation return HTTP 422.
- `POST /api/matches/{matchId}/ask` (FAN; accepts `{ "question": "..." }`)
- `POST /api/matches/{matchId}/simulate` (ADMIN; accepts a ball-ingestion body)
- `POST /api/admin/matches` (ADMIN; creates a live match with a selected
  first-batting team)
- `POST /api/admin/matches/{matchId}/balls` (ADMIN; persists an authoritative
  ball update and publishes it to connected match WebSocket clients)

The ball ingestion body includes `inningsNumber`, `runs`, `wicket`, `ballType`,
`legalBall`, `teamCode` (needed when starting a new innings), optional `over`,
and `commentary`. Each accepted ball receives a match-scoped sequence number;
the score transaction commits before the event is broadcast.

The demo fixture (`matchId=demo`) is seeded by Flyway. In development and
production, a single Spring scheduler generates and persists a cricket event
every three seconds by default. It resumes sequence numbers from persisted ball
events, rotates innings after 10 wickets or 20 overs, and is stopped cleanly
with the application. Set `MATCH_SIMULATOR_ENABLED=false` to disable the
background simulator. Admins can trigger an immediate generated delivery by
posting to `/api/matches/{matchId}/simulate` without a request body, or submit a
specific ball using the regular ingestion body.

AI commentary is queued after each ball is committed and persisted separately;
it never blocks the score feed. When Gemini is configured, it is asked for a
single line using only structured ball facts. If generation is unavailable,
the service emits a factual local fallback. Ask Match uses Gemini only to map a
question to a bounded set of supported intents; answers and all numbers are
then assembled from persisted match data. If AI classification is unavailable,
a local classifier is used, and unsupported questions are declined.

`GET /api/health` returns `{ "status": "ok" }`.

## Live WebSocket

Connect using the native WebSocket protocol:

```text
ws://localhost:8080/ws?matchId={matchId}&since={lastSequence}
```

The server replays committed events with a higher sequence number, then sends
live events. Clients can reconnect with their last contiguous sequence. Ball
and chat events are match-scoped; commentary is sent as an additional event
after it is generated and persisted. The WebSocket feed is read-only; score
ingestion is restricted to ADMIN HTTP requests. Set `CORS_ALLOWED_ORIGIN` to
control the allowed browser origin.

## Build and tests

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd package
```
