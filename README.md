# Krikbuzz Live — Real-Time Cricket Match Centre with AI

A full-stack real-time cricket match centre built with **Java 21, Spring Boot 4, Spring Security (JWT), Spring Data MongoDB, Raw WebSocket, React (Vite), Tailwind CSS**, and a **modular AI layer (Gemini / Groq)**.

> **Demo Match ID:** `demo` · **Format:** 2 innings × 5 overs · **Simulator:** 1 ball every 2.5s (loops indefinitely with strictly increasing `seq`)

## Live Links
- **Frontend (Vercel):** https://krikbuzz-live-teal.vercel.app
- **Backend (Render):** https://krikbuzz-live-backend-04du.onrender.com
- **Health Check:** https://krikbuzz-live-backend-04du.onrender.com/api/health
- **Architecture & Trade-offs:** See [ARCHITECTURE.md](./ARCHITECTURE.md)

*(Note: Render's free tier may spin down after inactivity; the first request after idle takes ~30–50 seconds to wake up.)*

---

## Feature Status

| Module / Requirement | Status | Notes |
|---|---|---|
| `GET /api/health` → `{"status":"ok"}` | ✅ Complete & Live | Verified on Render (`200 OK`) |
| **M1** Auth, BCrypt, JWT, `FAN` / `ADMIN` RBAC | ✅ Complete & Live | Signup always assigns `FAN`; `ADMIN` seeded via env vars |
| **M2** Live Scoreboard & Accurate Cricket Math | ✅ Complete & Live | Wides/no-balls excluded from legal balls; `RR = runs × 6 / legalBalls` |
| Looping 2.5s Simulator (`demo`, `cycle` + monotonic `seq`) | ✅ Complete & Live | Verified cycling past `Cycle #12`, `Seq #3824+` |
| **M3** Raw WebSocket `/ws?matchId=&since=` + Replay | ✅ Complete & Live | Buffer → DB replay → dedup flush → `LIVE` + `ConcurrentWebSocketSessionDecorator` |
| **M4** Next-Over Predictions, Locking & Leaderboard | ✅ Complete & Live | `0-5`, `6-10`, `11+`; lock on first ball; `10 / 3 / 0` idempotent scoring |
| **M5** Fan Chat, Rate Limiting (`429`) & Moderation (`422`) | ✅ Complete & Live | `5 msgs / 10s` sliding window + AI/local fallback filter + WS broadcast |
| **M6** Async AI Commentary + Grounded Ask the Match | ✅ Complete & Live | `AiProvider` supports `gemini`, `groq`, and deterministic `local-fallback` |
| Responsive Mobile-First React Dashboard | ✅ Complete & Live | Loading, empty, error states, keyboard focus rings, `aria-live` scoreboard |
| Automated Tests (JUnit 5 + Mockito) | ✅ Passing (`16/16`) | Scoring, replay dedup, auth/JWT, prediction lock/buckets, chat, AI grounding |
| `ARCHITECTURE.md` & `Dockerfile` & `vercel.json` | ✅ Complete | Multi-stage Java 21 Docker build + Vercel SPA rewrites |
| Bonus: Redis Pub/Sub (multi-instance) | ⏳ Not built | Scaling design documented in `ARCHITECTURE.md` |
| Bonus: AI innings summary / Push / PWA / Voice | ⏳ Not built | Parked until mandatory requirements complete |

---

## Test Logins

- **FAN Account (Self-Service):** Sign up directly at [`/signup`](https://krikbuzz-live-teal.vercel.app/signup) with any email/password — new registrations are **always** assigned the `FAN` role (even if the display name contains `"admin"`).
- **ADMIN Account:** Seeded securely on startup from environment variables (`ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_NAME`) — **no real admin password is committed to this repository**.
  - To test `ADMIN` controls locally, set your own `ADMIN_EMAIL` and `ADMIN_PASSWORD` env vars (see `.env.example`) and log in on `/login`.
  - When logged in as `ADMIN`, `POST /api/matches/demo/simulate` controls (`Bowl +1`, `Bowl Over`, `Pause/Resume`, `New Cycle`) appear on `/matches/demo`.

---

## Exact API Contract

| Method | Endpoint | Auth | Contract / Notes |
|---|---|---|---|
| `GET` | `/api/health` | Public | `{"status":"ok"}` |
| `POST` | `/api/auth/signup` | Public | `{email,password,name}` → `{token,user}` (always `FAN`) |
| `POST` | `/api/auth/login` | Public | `{email,password}` → `{token,user}` |
| `GET` | `/api/matches` | Public | Match list summaries |
| `GET` | `/api/matches/:id/state` | Public | Live scoreboard & player stats snapshot |
| `GET` | `/api/matches/:id/balls?since=<seq>` | Public | `{"balls":[...]}` ordered by ascending `seq` |
| `WS` | `/ws?matchId=<id>&since=<seq>` | Public | Raw WebSocket; balls include `"type":"ball"` & integer `"seq"` |
| `POST` | `/api/matches/:id/predictions` | `FAN` | `{innings,over,bucket}` (`"0-5"`, `"6-10"`, `"11+"`) |
| `GET` | `/api/matches/:id/leaderboard` | Public | Aggregated prediction points |
| `GET` | `/api/matches/:id/chat` | Public | Recent 50 chat messages |
| `POST` | `/api/matches/:id/chat` | Auth | `{text}` (`429` rate limit, `422` blocked) |
| `POST` | `/api/matches/:id/ask` | Auth | `{question}` → `{"answer":"..."}` |
| `POST` | `/api/matches/:id/simulate` | `ADMIN` | `{action:"tick"\|"pause"\|"resume"\|"restart", count:1}` |

---

## MongoDB Collections & Indexes

Guaranteed automatically on startup by `MongoIndexInitializer` (`auto-index-creation: false` prevents startup crashes on pre-existing Atlas index names):

- `users`: Unique index on `email`
- `matches`: Unique index on `matchId`
- `balls`: Unique compound index on `(matchId, seq)` + index on `(matchId, cycle, innings, over)`
- `ball_commentary`: Unique compound index on `(matchId, seq)`
- `predictions`: Unique compound index on `(userId, matchId, cycle, innings, over)` + index on `(matchId, settled)`
- `chat_messages`: Index on `(matchId, createdAt DESC)`

---

## Local Development Setup

See [`.env.example`](./.env.example) for every supported backend and frontend variable. **Never commit real `.env` files, passwords, or API keys.**

### 1. Backend (Java 21 + Spring Boot 4 + Maven Wrapper)
```powershell
cd d:\Krikbuzz\backend
$env:MONGODB_URI="mongodb+srv://<USER>:<PASS>@<CLUSTER>.mongodb.net/krikbuzz?retryWrites=true&w=majority"
$env:JWT_SECRET="replace-with-a-random-string-at-least-32-characters-long"
$env:ADMIN_EMAIL="admin@krikbuzz.local"
$env:ADMIN_PASSWORD="YourLocalAdminPassword123!"
$env:ADMIN_NAME="Match Admin"
# Optional AI provider (defaults to local-fallback when set to none):
$env:AI_PROVIDER="none"   # or "gemini" / "groq"
# $env:GEMINI_API_KEY="your-key"
# $env:GROQ_API_KEY="your-key"
.\mvnw.cmd spring-boot:run
```

### 2. Backend Unit Tests
```powershell
cd d:\Krikbuzz\backend
.\mvnw.cmd test -Dtest="!BackendApplicationTests"
```
Latest run: **`16 tests run, 0 failures, 0 errors` (`BUILD SUCCESS`)**.

### 3. Frontend (React 18 + Vite 6 + Tailwind CSS)
```powershell
cd d:\Krikbuzz\frontend
npm install
npm run dev
```
Open `http://localhost:5173`. Vite proxies `/api` and `/ws` directly to `http://localhost:8080`.

---

## Deployment Summary
- **Database:** MongoDB Atlas (M0 free tier, `retryWrites=true&w=majority`, Network Access `0.0.0.0/0`).
- **Backend (Render — Docker):** Root dir `backend`, builds with [backend/Dockerfile](./backend/Dockerfile). Set `MONGODB_URI`, `JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `CORS_ALLOWED_ORIGINS`, `AI_PROVIDER` (+ optional LLM key).
- **Frontend (Vercel — Vite):** Root dir `frontend`, SPA rewrites via [frontend/vercel.json](./frontend/vercel.json). Set `VITE_API_BASE_URL` (`https://...`) and `VITE_WS_BASE_URL` (`wss://...`).

---

## AI Usage Log

### Runtime AI in the Application
- Implemented behind one modular interface (`com.krikbuzz.backend.ai.AiProvider`) with pluggable implementations:
  - `GeminiAiProvider` (`gemini-2.0-flash`, REST HTTP client with configurable timeout)
  - `GroqAiProvider` (`llama-3.1-8b-instant`, OpenAI-compatible endpoint)
  - `NoOpAiProvider` (deterministic local fallback so the app runs cleanly without paid keys or during provider outages)
- **Live deployment note:** Deployed with `AI_PROVIDER=none` (fallback mode) to guarantee 24/7 uptime without exposing or exhausting personal API keys; switching to live Gemini or Groq requires only setting `AI_PROVIDER` + API key in Render.
- **Anti-hallucination design:** For Ask the Match, Java queries verified MongoDB stats and refuses off-topic/unavailable questions (e.g., weather forecasts).

### AI-Assisted Development Log
- Used an AI coding assistant during architecture review, Spring Boot 4 migration checks (`spring.mongodb.uri`, Jackson 3 `tools.jackson.databind.ObjectMapper`), boilerplate scaffolding, unit test authoring, and deployment debugging (`IndexOptionsConflict`, `CORS_ALLOWED_ORIGINS`, `w=majorit` typo, and word-boundary regex fix in `AskMatchService`).
- All code, architecture trade-offs, MongoDB indexes, replay buffering logic, and production verification steps were reviewed, tested, and verified live against MongoDB Atlas, Render, and Vercel.

---

## Package Layout

```text
backend/src/main/java/com/krikbuzz/backend/
├── auth/        # UserDocument, Role, AuthService, JwtService, JwtAuthenticationFilter, AuthController
├── match/       # MatchDocument, BallDocument, BallCommentaryDocument, ScoringService, MatchLockManager
├── simulator/   # DemoScript, MatchWriteService, MatchSimulatorService
├── realtime/    # MatchWebSocketHandler, MatchHandshakeInterceptor, ClientSessionState, MatchBroadcaster
├── prediction/  # PredictionBucket, PredictionDocument, PredictionService, PredictionController
├── chat/        # ChatMessageDocument, ChatRateLimiter, LocalModerationFilter, ChatService, ChatController
├── ai/          # AiProvider, GeminiAiProvider, GroqAiProvider, NoOpAiProvider, AiCommentaryService, AskMatchService
├── config/      # SecurityConfig, AsyncConfig, AdminSeeder, MongoIndexInitializer
├── controller/  # HealthController
└── exception/   # ApiException, ErrorResponse, GlobalExceptionHandler

frontend/src/
├── api/         # Axios client + auth, match, prediction, chat, AI API helpers
├── context/     # AuthContext (JWT + user session persistence)
├── hooks/       # useMatchSocket (state-first WS connect, replay, backoff, dedup)
├── components/  # Navbar, Scoreboard, BallFeed, PredictionPanel, Leaderboard, FanChat, AskMatchPanel, AdminControls
└── pages/       # HomePage, LoginPage, SignupPage, MatchPage
```
