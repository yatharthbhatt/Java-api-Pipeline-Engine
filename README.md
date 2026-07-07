# Enterprise API & Pipeline Management System

A **unified API Gateway + asynchronous ETL pipeline engine** with real-time monitoring, built with Spring Boot. The API layer ingests data, immediately returns `202 Accepted` with a **Job ID**, and offloads heavy processing to a multithreaded pipeline engine with retry logic and live status tracking. A visual dashboard provides observability.

> Semester mini-project demonstrating REST API design, JWT security, concurrency, scheduling, and observability.

---

## Features

- **JWT authentication** with role-based access (`ADMIN`, `USER`) via Spring Security
- **Dynamic endpoint registry** — register API paths at runtime and link them to pipelines
- **Asynchronous ETL engine** — Extract → Transform → Load on a tunable thread pool
- **Retry with exponential backoff** on the load stage
- **Cron scheduling** — pipelines can run on a schedule, registered at startup
- **CSV & JSON ingestion** via file upload or request body
- **Real-time dashboard** — Chart.js traffic/results charts, live job table, streaming log terminal
- **Swagger / OpenAPI** docs with JWT support
- **Structured logging** to console + rolling JSON file
- **H2 out-of-the-box**, switchable to PostgreSQL via a profile

---

## Tech Stack

| Layer | Technology |
|---|---|
| Framework | Spring Boot 3.2.5 (Java 17) |
| Build | Maven |
| Security | Spring Security + JWT (jjwt 0.12) |
| Database | H2 (default, in-memory) / PostgreSQL |
| ORM | Spring Data JPA / Hibernate |
| Async | `@Async` + `ThreadPoolTaskExecutor` |
| Scheduling | `@Scheduled` / `TaskScheduler` (cron) |
| API Docs | SpringDoc OpenAPI (Swagger UI) |
| Dashboard | Thymeleaf + Chart.js + vanilla JS |
| Parsing | Jackson (JSON) + OpenCSV (CSV) |

---

## Getting Started

### Prerequisites
- **JDK 17+**
- **Maven 3.9+** (or use your IDE's bundled Maven)

### Run (H2, zero config)
```bash
mvn spring-boot:run
```
The app starts on **http://localhost:8080**. H2 is in-memory, so no database install is needed.

### Optional: set a stable JWT secret
By default a random signing key is generated on each startup (fine for demos, but tokens are invalidated on restart). To keep tokens stable, copy the env template and set a secret:
```bash
cp .env.example .env
# edit .env and set JWT_SECRET (e.g. output of: openssl rand -hex 32)
```
The included VS Code launch config loads `.env` automatically. From the CLI, export the variable (or use your shell's dotenv tooling) before running.

### Optional: run against PostgreSQL
Start a PostgreSQL instance, set `DB_URL`/`DB_USERNAME`/`DB_PASSWORD` in `.env`, then:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

---

## Default Credentials

Seeded on first startup (see `DataInitializer`). **Demo only — change before any real deployment.**

| Role  | Username | Password   |
|-------|----------|------------|
| Admin | `admin`  | `admin123` |
| User  | `user`   | `user123`  |

---

## Key URLs

| URL | Description |
|---|---|
| `/login` | Dashboard login |
| `/dashboard` | Monitoring dashboard |
| `/swagger-ui.html` | Interactive API docs |
| `/h2-console` | H2 database console (dev) |

---

## Quick API Walkthrough

**1. Log in and grab a token**
```bash
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

**2. List pipelines** (use the token from step 1)
```bash
curl -s http://localhost:8080/api/pipelines \
  -H "Authorization: Bearer <TOKEN>"
```

**3. Upload a file to a pipeline** → returns `202 Accepted` + Job ID
```bash
curl -s -X POST http://localhost:8080/api/pipelines/1/upload \
  -H "Authorization: Bearer <TOKEN>" \
  -F "file=@sample-data/sales-data.csv"
```

**4. Track the job**
```bash
curl -s http://localhost:8080/api/jobs/<JOB_ID> \
  -H "Authorization: Bearer <TOKEN>"
```

Sample data lives in [`sample-data/`](sample-data/).

---

## Selected Endpoints

| Method | Path | Access | Description |
|---|---|---|---|
| POST | `/api/auth/register` | public | Register a `USER` account |
| POST | `/api/auth/login` | public | Get a JWT |
| GET  | `/api/pipelines` | auth | List pipeline configs |
| POST | `/api/pipelines` | admin | Create a pipeline config |
| POST | `/api/pipelines/{id}/trigger` | auth | Trigger a pipeline (`202`) |
| POST | `/api/pipelines/{id}/upload` | auth | Upload CSV/JSON and process (`202`) |
| GET  | `/api/jobs/{jobId}` | auth | Job status & progress |
| GET  | `/api/jobs/{jobId}/logs` | auth | Per-job logs |
| POST | `/api/endpoints` | admin | Register a dynamic endpoint |
| GET  | `/api/logs` | auth | Recent system logs |

---

## Architecture

```
                 ┌──────────────┐   202 + JobId   ┌────────────────────┐
  HTTP client ──▶│  API Gateway │────────────────▶│  Async Pipeline     │
   (CSV/JSON)    │  (controllers│                 │  Executor (thread   │
                 │   + JWT auth)│                 │  pool)              │
                 └──────┬───────┘                 │  Extract→Transform  │
                        │                         │  →Load (+ retry)    │
                        ▼                          └─────────┬──────────┘
                 ┌──────────────┐                            │
                 │   Database    │◀───────────────────────────┘
                 │ (H2/Postgres) │   jobs, logs, metrics
                 └──────┬───────┘
                        │
                 ┌──────▼───────┐   polling
                 │  Dashboard    │◀── (Chart.js + fetch)
                 └──────────────┘
```

---

## Project Structure

```
src/main/java/com/enterprise/pipeline/
├── config/       # async pool, scheduler, metrics filter, OpenAPI, seed data
├── controller/   # auth, pipelines, jobs, dynamic router, endpoints, logs, dashboard
├── dto/          # request/response payloads
├── model/        # JPA entities + enums
├── repository/   # Spring Data JPA repositories
├── security/     # JWT util/filter, security config, user details
└── service/      # pipeline executor, retry, scheduler, metrics
src/main/resources/
├── templates/    # dashboard.html, login.html (Thymeleaf)
├── static/       # dashboard.css, dashboard.js
├── application.properties            # H2 (default)
└── application-postgres.properties   # PostgreSQL profile
```

---

## Security Notes

- **No secrets are committed.** The JWT secret and DB password come from environment variables (`.env`, git-ignored). See [`.env.example`](.env.example).
- Default seed credentials are for **local demo only** — change them for anything beyond coursework.
- The H2 console and permissive CORS/CSRF settings are enabled for development convenience; harden them before production use.

---

## License

Released under the [MIT License](LICENSE).
