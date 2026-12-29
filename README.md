# CodeScope

**AI-Powered Software Change Impact Analysis Platform** - See the Impact Behind Every Code Change.

CodeScope compares two commits of a Java repository and shows what changed, which methods may be
affected, how risky the change looks and which existing tests to run.

## Features

- Accounts with JWT access tokens, rotating refresh tokens and admin/developer roles
- GitHub App connection with encrypted tokens
- Commit comparison with per-file differences (JGit)
- Detection of added, modified and deleted Java methods (JavaParser)
- Direct and indirect callers, with the chain that links them (Symbol Solver, JGraphT, React Flow)
- Explainable rule-based risk score from 0 to 100
- Recommendations of existing JUnit tests, with reasons
- Saved history, dashboard, admin page and audit log

## Architecture

```mermaid
flowchart LR
  UI[React + TypeScript] -->|REST| API[Spring Boot]
  API --> DB[(PostgreSQL)]
  API -->|read only| GH[GitHub]
  API --> A[JGit, JavaParser, JGraphT]
  AI[FastAPI service - placeholder]
```

Analysis flow: fetch, diff, parse, link calls, find impact, score risk, recommend tests, save.
Repository code is only read as text. It is never built or run.

## Requirements

Java 21, Node.js 26, PostgreSQL 18, Python 3.13 (AI service only) and Git.

## Setup (Windows PowerShell)

1. Create a PostgreSQL user and a database, both named `codescope`.
2. Register a GitHub App with read-only Contents and Pull requests permissions, and the callback
   URL `http://localhost:5173/github/callback`. Install it on your repositories.
3. Copy `.env.example` to `.env` and fill in the values. `JWT_SECRET` needs at least 32 bytes,
   and `GITHUB_TOKEN_KEY` is 32 random bytes in Base64. Never commit `.env`.
4. Start the backend: `cd backend; .\mvnw.cmd spring-boot:run`
5. In a second window: `cd frontend; npm.cmd install; npm.cmd run dev`
6. Open http://localhost:5173

API documentation: http://localhost:8080/swagger-ui/index.html

## Tests

| Part | Command |
|---|---|
| Backend (needs PostgreSQL) | `.\mvnw.cmd test` |
| Frontend | `npm.cmd test` |
| Browser test (backend running) | `npm.cmd run e2e` |
| AI service (see below) | `.\.venv\Scripts\python.exe -m pytest` |

AI service setup, inside `ai-service`: `py -3.13 -m venv .venv`, then
`.\.venv\Scripts\python.exe -m pip install -r requirements.lock.txt`

## Limitations

- The impact analysis follows static method and constructor calls only. Calls through interfaces,
  reflection, dependency injection, method references and many library types can be missed.
- The risk score uses hand-chosen weights. It has not been validated against real defects.
- Recommended tests are not executed by CodeScope.
- Limits: repositories up to 100 MB, 300 changed files, 500 Java files, search depth 5.
- Request limits are held in memory and reset on restart.
- Not implemented yet: machine-learning models, semantic test matching, pull requests,
  webhooks, background jobs and production deployment.

## Progress

See [PROGRESS.md](PROGRESS.md) and [design decisions](docs/adr/0001-core-choices.md).

## Release build

Run `powershell -ExecutionPolicy Bypass -File .\scripts\build-release.ps1`, then from `backend`:

    java -Xmx512m -jar target\codescope-backend-0.0.1-SNAPSHOT.jar --app.github.redirect-uri=http://localhost:8080/github/callback

Add that callback URL to the GitHub App, then open http://localhost:8080.
