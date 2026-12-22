# Krikbuzz Live — Real-Time Cricket Match Centre with AI

A full-stack real-time cricket match centre built with **Java 21, Spring Boot 4, Spring Security (JWT), Spring Data MongoDB, Raw WebSocket, React (Vite), Tailwind CSS**, and a **modular AI layer (Gemini / Groq)**.

> **Demo Match ID:** `demo` · **Format:** 2 innings × 5 overs · **Simulator:** 1 ball every 2.5s (loops indefinitely with strictly increasing `seq`)

---

## Architecture Overview

```text
React (Vite + Tailwind)
   ├── REST (Axios + JWT) ────────────────► Spring Boot Controllers
   │                                           ├── AuthService (BCrypt + JWT, FAN/ADMIN)
   │                                           ├── MatchService & ScoringService
   │                                           ├── MatchWriteService (per-match ReentrantLock + atomic $inc seq)
   │                                           ├── PredictionService (cycle-aware lock + idempotent 10/3/0 scoring)
   │                                           ├── ChatService (5 msg/10s limiter + AI/local moderation)
   │                                           └── AskMatchService (AI intent -> MongoDB verified stats -> answer)
   └── Raw WebSocket (/ws?matchId=&since=) ─► MatchWebSocketHandler + MatchBroadcaster
                                               ├── ConcurrentWebSocketSessionDecorator (slow client protection)
                                               ├── BUFFERING -> DB Replay -> Dedup Flush -> LIVE
                                               └── Async AiCommentaryService (@Async ai-worker pool)
                                                          │
                                                          ▼
                                                    MongoDB Atlas
```

### Package Layout (`backend/src/main/java/com/krikbuzz/backend/`)
- `auth` — Signup/Login, BCrypt hashing, JWT generation & filter, `FAN`/`ADMIN` roles.
- `match` — `MatchDocument`, `BallDocument`, `BallCommentaryDocument`, scoring rules, lock manager, match REST APIs.
- `simulator` — `DemoScript`, synchronized `MatchWriteService`, `@Scheduled(fixedRate = 2500)` loop, admin `/simulate` controls.
- `realtime` — Raw WebSocket handler, handshake query parser, `ClientSessionState` replay/buffer engine, `MatchBroadcaster`.
- `prediction` — Bucket validation (`0-5`, `6-10`, `11+`), server-side locking, idempotent settlement, leaderboard.
- `chat` — Sliding-window rate limiter (`5 / 10s`), local moderation fallback, chat history & real-time broadcast.
- `ai` — `AiProvider` interface, `GeminiAiProvider`, `GroqAiProvider`, `NoOpAiProvider`, async commentary, grounded Ask Match.
- `config` — `SecurityConfig`, `AsyncConfig`, `AdminSeeder`, `MongoIndexInitializer`.
- `exception` — `ApiException`, `ErrorResponse`, `GlobalExceptionHandler`.

---

## MongoDB Collections & Guaranteed Indexes

Created and verified automatically on startup by `MongoIndexInitializer`:

| Collection | Index | Type | Purpose |
|---|---|---|---|
| `users` | `{ email: 1 }` | **Unique** | Prevent duplicate accounts |
| `matches` | `{ matchId: 1 }` | **Unique** | Single document per match, atomic `lastSeq` counter |
| `balls` | `{ matchId: 1, seq: 1 }` | **Unique** | Strict monotonic sequence per match |
| `balls` | `{ matchId: 1, cycle: 1, innings: 1, over: 1 }` | Standard | Fast over run summation for prediction settlement |
| `ball_commentary` | `{ matchId: 1, seq: 1 }` | **Unique** | Decouples async AI writes from live ball inserts |
| `predictions` | `{ userId: 1, matchId: 1, cycle: 1, innings: 1, over: 1 }` | **Unique** | One prediction per user per over per cycle |
| `chat_messages` | `{ matchId: 1, createdAt: -1 }` | Standard | Fast recent chat history retrieval |

---

## Exact API Contract

| Method | Endpoint | Auth | Notes |
|---|---|---|---|
| `GET` | `/api/health` | Public | Returns `{"status":"ok"}` |
| `POST` | `/api/auth/signup` | Public | `{email,password,name}` → `{token,user}` (always `FAN`) |
| `POST` | `/api/auth/login` | Public | `{email,password}` → `{token,user}` |
| `GET` | `/api/matches` | Public | Match list summaries |
| `GET` | `/api/matches/:id/state` | Public | Live scoreboard & player stats |
| `GET` | `/api/matches/:id/balls?since=<seq>` | Public | Returns `{"balls":[...]}` ordered by `seq` |
| `WS` | `/ws?matchId=<id>&since=<seq>` | Public | Raw WebSocket; ball events contain `"type":"ball"` & integer `"seq"` |
| `POST` | `/api/matches/:id/predictions` | `FAN` | `{innings,over,bucket}` (`"0-5"`, `"6-10"`, `"11+"`) |
| `GET` | `/api/matches/:id/leaderboard` | Public | Aggregated prediction points |
| `GET` | `/api/matches/:id/chat` | Public | Recent 50 chat messages |
| `POST` | `/api/matches/:id/chat` | Auth | `{text}`; `429` if >5 msgs/10s, `422` if blocked |
| `POST` | `/api/matches/:id/ask` | Auth | `{question}` → `{"answer":"..."}` |
| `POST` | `/api/matches/:id/simulate` | `ADMIN` | `{action: "tick"|"pause"|"resume"|"restart", count: 1}` |

---

## Local Development Setup

### Environment Variables (never commit secrets!)
Copy `.env.example` values into your terminal session (or Render/Railway dashboard in production):

```powershell
# Required
$env:MONGODB_URI="mongodb+srv://<USER>:<PASS>@<CLUSTER>.mongodb.net/krikbuzz?retryWrites=true&w=majority"
$env:JWT_SECRET="replace-with-a-random-string-at-least-32-characters-long"

# Admin Seeding
$env:ADMIN_EMAIL="admin@krikbuzz.local"
$env:ADMIN_PASSWORD="StrongAdminPassword123!"
$env:ADMIN_NAME="Krikbuzz Admin"

# Optional AI (defaults to local-fallback when provider=none)
$env:AI_PROVIDER="gemini" # or "groq" or "none"
$env:GEMINI_API_KEY="your-gemini-key"
# or:
# $env:AI_PROVIDER="groq"
# $env:GROQ_API_KEY="your-groq-key"
```

### Run Backend
```powershell
cd d:\Krikbuzz\backend
.\mvnw.cmd spring-boot:run
```

### Run Backend Unit Tests
```powershell
cd d:\Krikbuzz\backend
.\mvnw.cmd test -Dtest="!BackendApplicationTests"
```

### Run Frontend
```powershell
cd d:\Krikbuzz\frontend
npm install
npm run dev
```
Open `http://localhost:5173`. Vite proxies `/api` and `/ws` to `http://localhost:8080`.

---

## Deployment Checklist

1. **MongoDB Atlas**
   - Create cluster & DB user, allow network access (`0.0.0.0/0` for Render/Railway).
   - Copy connection string into `MONGODB_URI`.
2. **Backend (Render / Railway)**
   - Root directory: `backend`
   - Build command: `./mvnw clean package -DskipTests`
   - Start command: `java -jar target/backend-0.0.1-SNAPSHOT.jar`
   - Set env vars: `MONGODB_URI`, `JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `CORS_ALLOWED_ORIGINS=<your-frontend-url>`, `AI_PROVIDER`, `GEMINI_API_KEY` (or `GROQ_API_KEY`).
3. **Frontend (Vercel / Netlify)**
   - Root directory: `frontend`
   - Build command: `npm run build`, output: `dist`
   - Env vars:
     - `VITE_API_BASE_URL=https://<your-backend-domain>`
     - `VITE_WS_BASE_URL=wss://<your-backend-domain>`

---

## Technical Evaluation Prep (Key Interview Questions)

1. **How does WebSocket replay prevent lost or duplicate balls?**
   - Client connects to `/ws?matchId=demo&since=10` **after** loading REST state.
   - Server registers the session in `BUFFERING` mode **before** reading MongoDB.
   - Live balls arriving during DB replay are queued in memory.
   - DB balls (`seq > since`) are sent ascending, then the buffer drains **under `synchronized (state)`**, dropping any `seq <= lastSentSeq`, and flips to `LIVE`.
   - Frontend also guards with `lastSeqRef` + `seenSeqsRef`.
2. **Why `seq` and `cycle` are separate?**
   - Because the demo match loops forever: `cycle` tracks match rounds (`1, 2, 3...`) so predictions and scoreboard stats reset per match, while `seq` increments atomically forever (`$inc: { lastSeq: 1 }`) so WebSocket replay never collides.
3. **How does prediction locking stay race-free?**
   - `MatchWriteService` and `PredictionService` share the same fair per-match `ReentrantLock`. A prediction cannot slip in after ball 1 of that over is written, and the unique index `(userId, matchId, cycle, innings, over)` blocks duplicate submissions even across concurrent requests.
4. **How do we prevent AI hallucinations in Ask the Match?**
   - The LLM only classifies intent (`TOP_SCORER`, `RUN_RATE`, `PLAYER_STATS`, etc.) and optionally polishes phrasing. **Java reads the exact verified stats from MongoDB** and refuses questions that are unsupported or reference unknown players.
5. **What breaks at 100,000 concurrent fans?**
   - Single JVM hits memory/FD limits holding 100k WebSocket sockets, and in-memory `ChatRateLimiter` / `ReentrantLock` / `matchSessions` don't share state across multiple nodes.
   - **Scaling path:**
     - Run multiple stateless WS/API instances behind an L7 load balancer.
     - Publish deliveries/chat/commentary through **Redis Pub/Sub** (or Kafka) so every instance fans out to its local WS sockets.
     - Move rate limiting to **Redis** (`ZSET`/Lua token bucket) and leader election for the simulator to a **distributed lease** (Redis/Mongo TTL lock) so only 1 node generates balls.
     - Add read replicas / cache hot `/state` responses in Redis (short TTL) so 100k page loads don't hit MongoDB directly.
