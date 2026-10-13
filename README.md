# Jobpipe

A self-hosted **job application pipeline tracker** — track every application, enforce a
status state machine, and get nudged to follow up when a recruiter goes quiet.

Built to demonstrate a clean, non-AI full-stack in the stacks I'm less visible in:

- **Backend:** Java 21 · Spring Boot 3.5 · Spring Security (JWT) · Spring Data JPA ·
  Flyway · PostgreSQL · WebSocket (STOMP) · Spring Scheduling · Caffeine · Micrometer/Prometheus
- **Frontend:** Vue 3 · Vite · TypeScript · Pinia · Vue Router · `@stomp/stompjs`
- **Ops:** single container, served by Spring Boot, deployed to **Google Cloud Run** via
  Terraform + Workload Identity Federation (keyless GitHub Actions)

No AI, no model calls. Deterministic state machine, scheduled reminders, live updates.

## Features

- Register / login with **JWT access + refresh tokens** (BCrypt-hashed passwords).
- Track applications: company, role, URL, location, salary, notes, applied date.
- A **status state machine** (`APPLIED → SCREENING → INTERVIEW → OFFER`, plus
  `REJECTED` / `WITHDRAWN`) that rejects illegal transitions server-side.
- A **scheduled follow-up job** that finds applications with no recent contact and pushes
  a live reminder over **STOMP WebSocket** (and records it in the timeline).
- A dashboard with per-stage counts, a pipeline bar, and a needs-follow-up counter.
- `/actuator/prometheus` metrics (e.g. `jobpipe.reminders.total`).

## Architecture

```
Vue 3 SPA (built, served from the jar)
        │  /api/**  REST  ·  /ws  STOMP  ·  /**  static SPA fallback
        ▼
Spring Boot (Java 21) ── JPA/Flyway ──► PostgreSQL
        │
        ├─ @Scheduled ReminderService ──► NotificationService (STOMP /user/queue/reminders)
        ├─ Caffeine cache ("stats", 60s TTL)
        └─ Micrometer / Prometheus
```

One container, one Cloud Run service — the Vue build is copied into
`src/main/resources/static` at image build time, so there is no CORS or separate host.

## Local development

```bash
# database
docker compose up -d

# backend (JDK 21; ./mvnw bundles Maven)
cd backend
DB_URL=jdbc:postgresql://localhost:5432/jobpipe \
DB_USERNAME=jobpipe DB_PASSWORD=jobpipe \
JWT_SECRET=dev-secret-please-change-me-32chars ./mvnw spring-boot:run

# frontend (proxies /api and /ws to :8080)
cd frontend
npm install
npm run dev
```

Open http://localhost:5173.

## Tests

```bash
# backend — unit + MockMvc + Testcontainers (needs a Docker daemon)
cd backend && ./mvnw test

# frontend — type-check + Vitest + build
cd frontend && npm run build && npm run test:unit
```

## Production build

```bash
docker build -t jobpipe .
docker run -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://... \
  -e DB_USERNAME=... -e DB_PASSWORD=... \
  -e JWT_SECRET=... jobpipe
```

## Deploy (Google Cloud Run)

1. Create a GCP project, enable billing, and provision the infra:

   ```bash
   cd infra
   cp terraform.tfvars.example terraform.tfvars   # set project_id + github_repo
   terraform apply
   ```

   This creates the Artifact Registry repo, the deployer service account, and the
   Workload Identity Federation pool (no long-lived keys).

2. Copy the Terraform outputs into GitHub repo **variables/secrets**:

   | Terraform output               | GitHub setting        |
   |--------------------------------|-----------------------|
   | `workload_identity_provider`   | var `WIF_PROVIDER`    |
   | `service_account_email`        | var `GCP_SA`          |
   | `artifact_registry_image` base | var `AR_IMAGE`        |
   | region's AR host (e.g. `southamerica-east1-docker.pkg.dev`) | var `AR_HOST` |
   | —                              | var `SERVICE_NAME` (e.g. `jobpipe`) |
   | —                              | var `REGION`          |
   | DB / JWT values                | secrets `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` |

3. Push to `master` — the deploy workflow builds the image, pushes to Artifact Registry,
   and deploys to Cloud Run.

Point the database at any managed Postgres reachable over JDBC (Neon, Supabase, Cloud SQL).
The app reads `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` and runs Flyway migrations on boot.

## Configuration

| Env var | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/jobpipe` | JDBC URL |
| `DB_USERNAME` / `DB_PASSWORD` | `jobpipe` | DB credentials |
| `JWT_SECRET` | dev-only value | HS256 signing key (≥ 32 bytes) |
| `JWT_ACCESS_EXPIRATION_MS` | `900000` | access token TTL |
| `JWT_REFRESH_EXPIRATION_MS` | `604800000` | refresh token TTL |
| `REMINDER_CRON` | `0 0 9 * * *` | follow-up schedule (cron) |
| `REMINDER_STALE_DAYS` | `3` | days without contact before a reminder |
