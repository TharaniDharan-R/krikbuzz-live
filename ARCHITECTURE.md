# Krikbuzz Live — Architecture & Engineering Design

This document explains the system architecture, MongoDB data model, real-time replay protocol, concurrency guarantees, AI grounding pipeline, key trade-offs, and horizontal scaling path for **Krikbuzz Live**.

---

## 1. High-Level System Architecture

```mermaid
flowchart LR
    Browser["React + Vite Client\n(Vercel)"]
    API["Spring Boot 4 API\nJava 21 (Render Docker)"]
    WS["Raw WebSocket Handler\n/ws?matchId=demo&since=seq"]
    Sim["MatchSimulatorService\n(@Scheduled 2.5s)"]
    Writer["MatchWriteService\n(Per-Match ReentrantLock)"]
    AsyncAI["AiCommentaryService\n(@Async ai-worker pool)"]
    AI["Modular AiProvider\nGemini / Groq / Fallback"]
    DB[("MongoDB Atlas\nReplica Set")]

    Browser -- "REST + JWT (Axios)" --> API
    Browser <-- "wss:// Raw WebSocket" --> WS
    API --> Writer
    API --> DB
    API --> AI
    Sim --> Writer
    Writer -- "1. Atomic $inc + Save" --> DB
    Writer -- "2. Immediate Broadcast" --> WS
    Writer -- "3. Off-thread Trigger" --> AsyncAI
    AsyncAI --> AI
    AsyncAI --> DB
    AsyncAI -- "commentary event" --> WS
```

---

## 2. Raw WebSocket Replay & Reconnection Protocol

Why not Socket.IO or STOMP? The assignment contract requires a **raw WebSocket** endpoint (`/ws?matchId=<id>&since=<seq>`). To guarantee **zero lost, duplicate, or out-of-order deliveries** during reconnects:

```mermaid
sequenceDiagram
    participant C as React Client
    participant H as MatchWebSocketHandler
    participant S as ClientSessionState
    participant DB as MongoDB (balls)
    participant B as MatchBroadcaster

    C->>C: Load GET /api/matches/demo/state & /balls
    C->>H: Connect WS /ws?matchId=demo&since=100
    H->>S: Create state (buffering = true, lastSentSeq = 100)
    H->>B: Register session BEFORE querying DB
    par Live ball arrives mid-replay
        B->>S: onBallEvent(seq=102) -> queued in buffer
    and DB Replay
        H->>DB: find(matchId="demo", seq > 100) ASC
        DB-->>H: [101, 102]
        H->>S: sendReplayedBall(101) -> sent, lastSentSeq=101
        H->>S: sendReplayedBall(102) -> sent, lastSentSeq=102
    end
    H->>S: flushBufferAndGoLive() (synchronized)
    S->>S: Drop buffered seq <= 102, send seq > 102, buffering=false
    Note over C,S: Subsequent live balls (103, 104...) sent directly.<br/>Client also guards with lastSeqRef + seenSeqsRef.
```

**Slow-client protection:** Every session is wrapped in Spring's `ConcurrentWebSocketSessionDecorator(session, 5000ms, 128KB)` so a stalled mobile browser cannot block broadcasts to healthy fans or cause concurrent frame writes.

---

## 3. MongoDB Data Model & Indexes

MongoDB was chosen for flexible delivery/match snapshot documents, fast ordered range scans on `(matchId, seq)`, and zero-ORM schema evolution across match formats. Because local/standalone MongoDB does not always provide multi-document transactions, integrity is enforced via **single-document atomic updates**, **per-match locking**, **unique indexes**, and **idempotent settlement flags**.

| Collection | Key Fields | Indexes | Purpose |
|---|---|---|---|
| `users` | `_id`, `email`, `passwordHash` (BCrypt), `name`, `role` (`FAN`/`ADMIN`), `createdAt` | Unique `{ email: 1 }` | Authentication & RBAC |
| `matches` | `matchId`, `title`, `status`, `cycle`, `lastSeq`, `innings`, `over`, `legalBallsInInnings`, `runs`, `wickets`, `striker`, `nonStriker`, `bowler`, `battingStats`, `bowlingStats`, `paused` | Unique `{ matchId: 1 }` | Single authoritative scoreboard snapshot & monotonic sequence counter |
| `balls` | `matchId`, `seq`, `cycle`, `innings`, `over`, `ball`, `runs`, `batRuns`, `extraRuns`, `extraType`, `legal`, `wicket`, `batsman`, `bowler`, `totalRuns`, `totalWickets`, `runRate`, `oversDisplay`, `eventLabel` | Unique `{ matchId: 1, seq: 1 }`; `{ matchId: 1, cycle: 1, innings: 1, over: 1 }` | Immutable delivery log for replay & over-run summation |
| `ball_commentary` | `matchId`, `seq`, `text`, `provider`, `createdAt` | Unique `{ matchId: 1, seq: 1 }` | Decouples async AI writes from hot `balls` inserts |
| `predictions` | `userId`, `userName`, `matchId`, `cycle`, `innings`, `over`, `bucket`, `settled`, `actualRuns`, `actualBucket`, `pointsAwarded` | Unique `{ userId: 1, matchId: 1, cycle: 1, innings: 1, over: 1 }`; `{ matchId: 1, settled: 1 }` | One prediction per user per over per cycle + leaderboard |
| `chat_messages` | `matchId`, `userId`, `userName`, `userRole`, `text`, `createdAt` | `{ matchId: 1, createdAt: -1 }` | Match-specific fan chat history |

Indexes are explicitly ensured on startup by `MongoIndexInitializer` (with `spring.data.mongodb.auto-index-creation: false` so startup never crashes on pre-existing Atlas index names).

### Why `seq` and `cycle` Are Separate
Because the `demo` match runs forever and restarts after 2 innings of 5 overs:
- **`seq`** **never resets** (`1, 2, ..., 562, 563, ..., 3824, ...`) — incremented atomically via `$inc: { lastSeq: 1 }`. WebSocket replay uses `seq` seamlessly across match loops.
- **`cycle`** increments (`1, 2, 3, ...`) each time a new demo match begins — so over predictions, batting stats, and bowling stats cleanly scope to the current match round.

---

## 4. Concurrency & Integrity Guarantees

1. **Single Authoritative Ball Writer (`MatchWriteService`)**: Both the `@Scheduled(fixedRate = 2500)` simulator and `ADMIN` `POST /api/matches/:id/simulate` funnel through `MatchWriteService` under a fair per-match `ReentrantLock` (`MatchLockManager`).
2. **Race-Free Prediction Locking (`PredictionService`)**: Acquires the **exact same per-match lock** before verifying that the target over has not started. A prediction arriving simultaneously with delivery 1 of that over is strictly ordered before or after the delivery.
3. **Idempotent Settlement**: Settling an over updates predictions with filter `{ _id: predId, settled: false }`, guaranteeing points (`10` exact, `3` adjacent, `0` otherwise) can never be double-counted.
4. **Chat Abuse & Flood Protection (`ChatService`)**: Enforces an in-memory sliding-window rate limit (`5 messages / 10s` per user → HTTP `429`) **before** calling AI moderation (`422` when blocked), preventing spammers from exhausting LLM API quota. A local word-list filter guarantees moderation still works if the AI provider is unconfigured or times out.
5. **Non-Blocking AI Commentary**: `AiCommentaryService` runs on a dedicated `@Async("aiTaskExecutor")` pool *after* live WebSocket fan-out, so slow LLM calls never delay the scoreboard or delivery stream.

---

## 5. Grounded "Ask the Match" AI Pipeline

To prevent LLM hallucinations:
1. **Intent Classification**: `AiProvider.classifyMatchQuestion` (or word-boundary local fallback using `\b(rr|crr|run rate)\b` and `\bovers?\b` so words like `"tomorrow"` or `"cover"` never false-match) outputs `INTENT|PLAYER`.
2. **Authoritative Lookup**: Java queries verified fields directly from MongoDB (`MatchDocument`: runs, wickets, overs, run rate, target, `battingStats`, `bowlingStats`).
3. **Grounded Response / Refusal**: Only verified facts are passed to the LLM to polish into 1–2 concise sentences. Unrecognized or off-topic questions are explicitly refused instead of guessing.

---

## 6. Key Design Trade-offs

| Decision | Benefit | Trade-off / Alternative |
|---|---|---|
| Raw Spring WebSocket vs STOMP/Socket.IO | Matches exact `/ws?matchId=&since=` contract; minimal framing overhead; full replay control | Manual buffer/reconnect state (`ClientSessionState`) instead of broker abstractions |
| Single-instance `ReentrantLock` & in-memory WS registry | Zero extra infrastructure; simple, fast, reliable on 1 backend instance | Must move to Redis Pub/Sub + distributed lock when scaling horizontally |
| Separate `ball_commentary` collection | Prevents async AI write contention on live `balls` docs | Requires 1 extra lookup (`findByMatchIdAndSeqIn`) when serving REST history |
| In-memory sliding-window `ChatRateLimiter` | Sub-millisecond enforcement; zero DB writes per blocked spam message | State resets on server restart; per-node only until moved to Redis |
| `AiProvider` interface + deterministic fallbacks | Swap Gemini ↔ Groq via env vars; app never crashes if LLM keys are absent or rate-limited | Fallback commentary/phrasing is template-based rather than generative |
| Stateless JWT auth (no server sessions) | Scales horizontally; clean REST security; browser sends `Authorization: Bearer` | Tokens live until expiration unless paired with a revocation list |

---

## 7. Scaling to 100,000 Concurrent Fans

At 100,000 concurrent viewers, a **single JVM instance breaks** first on:
- Open WebSocket memory/file-descriptor limits & single-node broadcast CPU loop.
- Non-shared in-memory state (`matchSessions`, `ChatRateLimiter`, `ReentrantLock`).
- MongoDB Atlas connection/read saturation from 100k simultaneous initial `/state` loads.

**Horizontal Scaling Blueprint:**
1. **Stateless API + WS Fleet**: Run multiple Spring Boot pods behind an L7 load balancer (ALB / Cloudflare) with WebSocket support.
2. **Redis Pub/Sub Backplane**: `MatchWriteService` publishes `ball`, `commentary`, `chat`, `state`, and `leaderboard` events to Redis channels; every WS node subscribes and fans out to its locally connected sockets.
3. **Single Simulator Leader**: Replace per-JVM `@Scheduled` execution with a **distributed lease lock** (Redis TTL lock or MongoDB lease document) so exactly one node generates balls.
4. **Shared Rate Limiter & Hot State Cache**: Move `ChatRateLimiter` to Redis (`ZSET` / Lua token bucket) and cache `/api/matches/:id/state` in Redis with a 1–2s TTL to shield MongoDB from read spikes.
5. **Backpressure & Replay Tiering**: Serve hot recent `balls` from a Redis stream/ring buffer before falling back to MongoDB Atlas read replicas.
