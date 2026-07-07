# Enterprise API & Pipeline Management System — Implementation Plan

## Overview

This project builds a **unified infrastructure** that separates data receipt from data processing. An API Gateway ingests data, returns a `202 Accepted` with a Job ID, and offloads heavy processing to an asynchronous, multithreaded pipeline engine with retry logic and real-time status tracking. A visual dashboard provides observability.

---

## Technology Stack

| Layer | Technology |
|---|---|
| Framework | **Spring Boot 3.x** (Java 17+) |
| Build | **Maven** |
| Security | **Spring Security + JWT (jjwt)** |
| Database | **H2** (embedded, dev) — easy to run with no install; switchable to PostgreSQL |
| ORM | **Spring Data JPA / Hibernate** |
| Async/Concurrency | **Java ExecutorService** / Spring `@Async` |
| Scheduling | **Spring `@Scheduled`** (Cron) |
| API Docs | **SpringDoc OpenAPI (Swagger UI)** |
| Logging | **SLF4J + Logback** (JSON structured) |
| Dashboard | **Thymeleaf + Chart.js + vanilla JS** |
| Data Parsing | **Jackson (JSON) + OpenCSV (CSV)** |

> [!IMPORTANT]
> Using **H2 in-memory database** so the project runs out-of-the-box with zero external dependencies (no PostgreSQL install needed). The JPA entities are database-agnostic and can be switched via `application.properties`.

---

## User Review Required

> [!IMPORTANT]
> **Database Choice**: The plan uses H2 embedded database for simplicity. If you want PostgreSQL instead, you'll need a running PostgreSQL instance. Please confirm.

> [!IMPORTANT]
> **Java Version**: This requires Java 17+. Please confirm you have a JDK installed, or I can guide you through installation.

---

## Proposed Changes

The entire project will be a single Spring Boot Maven application at `d:\SAJAL\EXTRA\Miniproject`.

### Project Skeleton

#### [NEW] pom.xml
Maven project descriptor with all dependencies: Spring Boot Starter Web, Security, Data JPA, Thymeleaf, H2, springdoc-openapi, jjwt, opencsv, logback.

#### [NEW] src/main/resources/application.properties
Database config (H2 console enabled), JWT secret, thread pool sizing, logging config.

#### [NEW] src/main/resources/logback-spring.xml
JSON-structured logging to both console and rolling file.

---

### Phase A: API Management Layer

#### Security & Authentication

#### [NEW] `model/User.java`
JPA entity for users with roles (ADMIN, USER).

#### [NEW] `model/Role.java`
Enum for user roles.

#### [NEW] `dto/AuthRequest.java` / `dto/AuthResponse.java`
Login request/response DTOs.

#### [NEW] `security/JwtUtil.java`
JWT token generation, validation, and claim extraction using `jjwt`.

#### [NEW] `security/JwtAuthFilter.java`
Spring Security filter that intercepts requests, validates JWT from `Authorization` header.

#### [NEW] `security/SecurityConfig.java`
Spring Security configuration — stateless sessions, JWT filter chain, password encoder, public vs protected paths.

#### [NEW] `controller/AuthController.java`
`POST /api/auth/register` and `POST /api/auth/login` endpoints.

#### Dynamic Endpoint Management

#### [NEW] `model/DynamicEndpoint.java`
JPA entity storing registered dynamic API paths, HTTP methods, and linked pipeline IDs.

#### [NEW] `repository/DynamicEndpointRepository.java`
Spring Data JPA repository.

#### [NEW] `controller/EndpointRegistryController.java`
Admin-only CRUD endpoints to register/update/delete dynamic API endpoints.

#### [NEW] `controller/DynamicRouterController.java`
A catch-all `@RequestMapping("/api/dynamic/**")` controller that looks up the dynamic endpoint registry, validates the request, and triggers the linked pipeline.

#### Swagger/OpenAPI

#### [NEW] `config/OpenApiConfig.java`
SpringDoc configuration with JWT security scheme for Swagger UI. Auto-generates docs at `/swagger-ui.html`.

---

### Phase B: Pipeline Execution Engine

#### Core Pipeline Models

#### [NEW] `model/PipelineConfig.java`
JPA entity representing a pipeline definition (name, description, input type, cron expression, etc.).

#### [NEW] `model/PipelineJob.java`
JPA entity tracking individual pipeline runs. Fields: `jobId` (UUID), `status` (PENDING/RUNNING/COMPLETED/FAILED), `startTime`, `endTime`, `errorMessage`, `retryCount`, `totalRows`, `processedRows`.

#### [NEW] `model/JobStatus.java`
Enum: `PENDING`, `RUNNING`, `COMPLETED`, `FAILED`.

#### [NEW] `model/PipelineLog.java`
JPA entity for per-job structured log entries (timestamp, level, message, exception).

#### Pipeline Service

#### [NEW] `config/AsyncConfig.java`
Configures a `ThreadPoolTaskExecutor` with tunable core/max pool sizes.

#### [NEW] `service/PipelineExecutor.java`
Core async service annotated with `@Async`. Implements the ETL lifecycle:
- **Extract**: Streaming read of CSV/JSON using OpenCSV/Jackson
- **Transform**: Null handling, format normalization, field sanitization
- **Load**: Hibernate batch insert with `flush()` + `clear()` every N rows

#### [NEW] `service/RetryService.java`
Exponential backoff retry logic (up to 3 retries) wrapping each pipeline stage. Catches `TimeoutException`, `DataAccessException`.

#### [NEW] `controller/PipelineController.java`
- `POST /api/pipelines` — Create pipeline config (admin)
- `GET /api/pipelines` — List all pipelines
- `POST /api/pipelines/{id}/trigger` — Manually trigger a pipeline, returns `202 Accepted` + Job ID
- `POST /api/pipelines/{id}/upload` — Upload CSV/JSON file, triggers pipeline
- `GET /api/jobs/{jobId}` — Get job status & progress

#### Scheduling

#### [NEW] `service/PipelineScheduler.java`
On application startup, reads all `PipelineConfig` entries with cron expressions and registers them with Spring's `TaskScheduler`. Supports dynamic add/remove of scheduled tasks at runtime.

---

### Phase C: DevOps, Monitoring & Observability

#### Centralized Logging

#### [NEW] `model/SystemLog.java`
JPA entity persisting structured log entries to the database.

#### [NEW] `service/DatabaseLogAppender.java`
Custom Logback appender that writes log events to the `SystemLog` table.

#### [NEW] `controller/LogController.java`
REST endpoints to query logs with filtering (level, time range, keyword).

#### Visual Health Dashboard

#### [NEW] `controller/DashboardController.java`
Thymeleaf controller serving the dashboard pages.

#### [NEW] `service/MetricsService.java`
Aggregates metrics: API traffic over time, pipeline success/failure counts, active jobs, system health.

#### [NEW] `src/main/resources/templates/dashboard.html`
Main dashboard page with:
- **Time-series line chart** of API requests (Chart.js)
- **Pie chart** of pipeline success vs failure ratios
- **Real-time scrolling log terminal** (polling via JS fetch)
- **Active jobs table** with status badges
- **Pipeline management section**

#### [NEW] `src/main/resources/templates/login.html`
Login page for the dashboard.

#### [NEW] `src/main/resources/templates/fragments/` (header, sidebar, etc.)
Reusable Thymeleaf fragments for the dashboard layout.

#### [NEW] `src/main/resources/static/css/dashboard.css`
Premium dark-mode dashboard styling with glassmorphism, gradients, and micro-animations.

#### [NEW] `src/main/resources/static/js/dashboard.js`
Chart.js initialization, real-time log polling, job status refresh.

---

### Data Initialization

#### [NEW] `config/DataInitializer.java`
`CommandLineRunner` that seeds:
- A default admin user (`admin` / `admin123`)
- A sample pipeline configuration
- Sample dynamic endpoint

---

## Project Directory Structure

```
d:\SAJAL\EXTRA\Miniproject\
├── pom.xml
├── Synopsis.pdf
└── src/
    └── main/
        ├── java/com/enterprise/pipeline/
        │   ├── PipelineApplication.java
        │   ├── config/
        │   │   ├── AsyncConfig.java
        │   │   ├── OpenApiConfig.java
        │   │   └── DataInitializer.java
        │   ├── security/
        │   │   ├── JwtUtil.java
        │   │   ├── JwtAuthFilter.java
        │   │   └── SecurityConfig.java
        │   ├── model/
        │   │   ├── User.java
        │   │   ├── Role.java
        │   │   ├── DynamicEndpoint.java
        │   │   ├── PipelineConfig.java
        │   │   ├── PipelineJob.java
        │   │   ├── JobStatus.java
        │   │   ├── PipelineLog.java
        │   │   └── SystemLog.java
        │   ├── dto/
        │   │   ├── AuthRequest.java
        │   │   ├── AuthResponse.java
        │   │   └── ...
        │   ├── repository/
        │   │   ├── UserRepository.java
        │   │   ├── DynamicEndpointRepository.java
        │   │   ├── PipelineConfigRepository.java
        │   │   ├── PipelineJobRepository.java
        │   │   ├── PipelineLogRepository.java
        │   │   └── SystemLogRepository.java
        │   ├── service/
        │   │   ├── PipelineExecutor.java
        │   │   ├── RetryService.java
        │   │   ├── PipelineScheduler.java
        │   │   ├── MetricsService.java
        │   │   └── DatabaseLogAppender.java
        │   └── controller/
        │       ├── AuthController.java
        │       ├── EndpointRegistryController.java
        │       ├── DynamicRouterController.java
        │       ├── PipelineController.java
        │       ├── LogController.java
        │       └── DashboardController.java
        └── resources/
            ├── application.properties
            ├── logback-spring.xml
            ├── templates/
            │   ├── dashboard.html
            │   ├── login.html
            │   └── fragments/
            └── static/
                ├── css/dashboard.css
                └── js/dashboard.js
```

---

## Verification Plan

### Automated Tests
1. `mvn clean compile` — Ensure the project compiles
2. `mvn spring-boot:run` — Start the application
3. Test auth flow: `POST /api/auth/register`, `POST /api/auth/login` → JWT token
4. Test pipeline trigger: `POST /api/pipelines/{id}/upload` with a sample CSV → `202 Accepted`
5. Test job tracking: `GET /api/jobs/{jobId}` → status progression
6. Test Swagger UI at `/swagger-ui.html`
7. Test dashboard at `/dashboard`

### Manual Verification
- Browser walkthrough of the dashboard with charts and live logs
- Upload a sample CSV and watch the pipeline execute
- Verify retry logic by checking job logs

---

## Execution Order

1. **Maven project setup** (pom.xml, application.properties, main class)
2. **Models & Repositories** (all JPA entities)
3. **Security layer** (JWT, Spring Security config)
4. **Auth controller** (register/login)
5. **Pipeline engine** (executor, retry, scheduler)
6. **Pipeline controller** (trigger, upload, status)
7. **Dynamic endpoint management**
8. **Logging & metrics services**
9. **Dashboard** (Thymeleaf + Chart.js + CSS)
10. **Data initializer** (seed data)
11. **Compile & run**
