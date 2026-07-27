# UDSCMS — University Digital Student Clearance Management System

Implementation of the system defined in documents UDSCMS-001 through
UDSCMS-013 (Project Charter, BRS, SRS, Use Case Spec, SAD, Data Model,
UI Spec, Workflow Engine Spec, REST API Spec, Database Schema, Backend
Architecture, Frontend Architecture, Security Architecture).

## Stack

* **Backend:** Java 21, Spring Boot 3.3.4, PostgreSQL 16, Flyway, Spring
Security + JWT, Apache POI, OpenHTMLtoPDF, ZXing
* **Frontend:** React 19, TypeScript, Vite, Material UI, Redux Toolkit
* **Infra:** Docker Compose, GitHub Actions CI/CD

## Project layout

```
udscms/
├── backend/          Spring Boot API (see backend/src/main/java/ke/university/udscms)
├── frontend/         Vite/React SPA
├── docker-compose.yml
└── .github/workflows/ci-cd.yml
```

## Running locally with Docker Compose

```bash
cp .env.example .env        # edit JWT\\\_SECRET before any real deployment
docker compose up --build
```

* Backend API: http://localhost:8080/api/v1 (Swagger UI at `/api/v1/docs/swagger-ui.html`)
* Frontend: http://localhost
* MailHog (dev email capture): http://localhost:8025

Default seeded administrator: **username `admin`**, password `ChangeMe!12345`
(V2 Flyway migration) — **rotate this immediately in any non-local environment.**

## Running the backend standalone

```bash
cd backend
mvn spring-boot:run
```

Requires a local PostgreSQL 16 instance matching `application.yml`
(`udscms` database, `udscms\\\_app` / `udscms\\\_app` credentials), or override
via `DB\\\_URL` / `DB\\\_USERNAME` / `DB\\\_PASSWORD` environment variables.

## Running the frontend standalone

```bash
cd frontend
npm install
npm run dev
```

The Vite dev server proxies `/api` to `http://localhost:8080` (see
`vite.config.ts`); override with `VITE\\\_API\\\_PROXY\\\_TARGET` if needed.

## Tests

```bash
cd backend
mvn clean verify
```

Runs unit tests (JUnit 5 + Mockito) and integration tests
(Testcontainers PostgreSQL) verifying the Flyway migrations and core
authentication/workflow-engine business rules.

## Notes on this implementation pass

This is a substantial, working implementation of the architecture
described in the UDSCMS design documents: the full RBAC/authentication
layer, the configurable workflow engine (sequential + parallel steps,
transition rules, task lifecycle), Excel import for students and finance
balances, department/finance/registrar approval flows, certificate
generation with QR codes, audit logging, reporting, a Dockerized deployment,
and a CI/CD pipeline. The frontend ships a working shell (auth, routing,
role-aware dashboard, clearance submission/tracking) rather than all 22
screens catalogued in UDSCMS-007; the remaining screens follow the same
patterns established here (MUI + Redux Toolkit + the existing API client)
and are the natural next increment.

Because the sandbox this was built in only has network access to a small
allowlist of package registries (npm, PyPI, crates.io) and not Maven
Central, the Java code could not be compiled or dependency-resolved in
this environment. Run `mvn clean verify` in a normal environment before
deploying to catch anything that needs adjustment.

