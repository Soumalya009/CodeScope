# CodeScope

**AI-Powered Software Change Impact Analysis Platform** - See the Impact Behind Every Code Change.

CodeScope compares two commits of a Java repository and shows what changed, which methods may be
affected, how risky the change looks and which existing tests to run.

## Features

- Accounts with JWT access tokens, rotating refresh tokens and admin/developer roles
- Optional Google sign-in, and password reset by email link
- GitHub App connection with encrypted tokens
- Commit comparison with per-file differences (JGit)
- Detection of added, modified and deleted Java methods (JavaParser)
- Direct and indirect impact, including overrides and interface implementations
  (Symbol Solver, JGraphT, React Flow)
- Explainable rule-based risk score from 0 to 100
- Test recommendations from call links, names and semantic similarity (Sentence Transformers)
- Saved history, dashboard, admin page and audit log

## Screenshots

### Dashboard
![Dashboard](docs/screenshots/dashboard.png)

### Impact graph
![Impact graph](docs/screenshots/impact-graph.png)

### Risk score
![Risk score](docs/screenshots/risk-score.png)

### Recommended tests
![Recommended tests](docs/screenshots/recommendations.png)

## Architecture

```mermaid
flowchart LR
  UI[React + TypeScript] -->|REST| API[Spring Boot]
  API --> DB[(PostgreSQL)]
  API -->|read only| GH[GitHub]
  API --> A[JGit, JavaParser, JGraphT]
  API -->|method and test names| AI[FastAPI + all-MiniLM-L6-v2]
```

Analysis flow: fetch, diff, parse, link calls, find impact, score risk, recommend tests, save.
Repository code is only read as text. It is never built or run.

## Requirements

Java 21, Node.js 26, PostgreSQL 18, Git, and Python 3.13 for the optional AI service.

## Setup (Windows PowerShell)

1. Create a PostgreSQL user and a database, both named `codescope`.
2. Register a GitHub App with read-only Contents and Pull requests permissions, and the callback
   URL `http://localhost:5173/github/callback`. Install it on your repositories.
3. Copy `.env.example` to `.env` and fill in the values. `JWT_SECRET` needs at least 32 bytes,
   and `GITHUB_TOKEN_KEY` is 32 random bytes in Base64. Never commit `.env`.
4. Optional, for Google sign-in: create an OAuth client of type "Web application" in the Google
   Cloud Console, add `http://localhost` and `http://localhost:5173` as authorised JavaScript
   origins, and set `GOOGLE_CLIENT_ID` in `.env`.
5. Start the backend: `cd backend; .\mvnw.cmd spring-boot:run`
6. In a second window: `cd frontend; npm.cmd install; npm.cmd run dev`
7. Open http://localhost:5173

### AI service (optional)

Without it, analysis still works but gives no `SIMILAR` test suggestions.

    cd ai-service
    py -3.13 -m venv .venv
    .\.venv\Scripts\python.exe -m pip install -r requirements.lock.txt -r requirements-ml.txt
    .\.venv\Scripts\python.exe -m uvicorn app.main:app --port 8000

The model is downloaded on first use.

## Tests

| Part | Command |
|---|---|
| Backend (needs PostgreSQL) | `.\mvnw.cmd test` |
| Frontend | `npm.cmd test` |
| Browser test (backend running) | `npm.cmd run e2e` |
| AI service | `.\.venv\Scripts\python.exe -m pytest` |

API documentation: http://localhost:8080/swagger-ui/index.html

## Release build

Run `powershell -ExecutionPolicy Bypass -File .\scripts\build-release.ps1`, then from `backend`:

    java -Xmx512m -jar target\codescope-backend-0.0.1-SNAPSHOT.jar --app.github.redirect-uri=http://localhost:8080/github/callback --app.public-url=http://localhost:8080

Add that callback URL to the GitHub App, then open http://localhost:8080.

## Limitations

- Static analysis can miss reflection, dependency injection wiring, method references,
  generic interface implementations and many library types.
- The risk score uses hand-chosen weights and is not validated against real defects.
- Semantic matches compare names only. The 0.30 cut-off has not been tuned.
- Recommended tests are not executed.
- Limits: repositories up to 100 MB, 300 changed files, 500 Java files, search depth 5.
- Request limits are held in memory.
- Not implemented: machine-learning risk models, pull requests, webhooks, background jobs
  and online deployment.

## Progress

See [PROGRESS.md](PROGRESS.md) and [design decisions](docs/adr/0001-core-choices.md).
