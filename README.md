# UDSCMS — University Digital Student Clearance Management System

A full-stack implementation of the system defined in documents UDSCMS-001
through UDSCMS-013: a workflow-driven web application that automates
student graduation clearance across university departments.

**Stack:** Java 21 / Spring Boot 3.3.4 (backend) · PostgreSQL 16 (database)
· React 19 / TypeScript / Vite (frontend) · Docker (optional)

---

## Table of Contents

1. [Prerequisites](#1-prerequisites)
2. [Project structure](#2-project-structure)
3. [Option A — Run everything with Docker (fastest)](#3-option-a--run-everything-with-docker-fastest)
4. [Option B — Run manually in VS Code (recommended for development)](#4-option-b--run-manually-in-vs-code-recommended-for-development)
   - [4.1 Install VS Code extensions](#41-install-vs-code-extensions)
   - [4.2 Install and set up PostgreSQL](#42-install-and-set-up-postgresql)
   - [4.3 Create the database and user](#43-create-the-database-and-user)
   - [4.4 Configure the backend](#44-configure-the-backend)
   - [4.5 Run the backend from VS Code](#45-run-the-backend-from-vs-code)
   - [4.6 Verify the backend is running](#46-verify-the-backend-is-running)
   - [4.7 Run the frontend from VS Code](#47-run-the-frontend-from-vs-code)
5. [Default login](#5-default-login)
6. [Running tests](#6-running-tests)
7. [Common problems & fixes](#7-common-problems--fixes)
8. [Environment variable reference](#8-environment-variable-reference)

---

## 1. Prerequisites

Install these before you start. Version numbers matter — the project is
built against Java 21 and PostgreSQL 16 specifically.

| Tool | Version | Download |
|---|---|---|
| VS Code | latest | https://code.visualstudio.com/ |
| Java JDK | 21 (Temurin recommended) | https://adoptium.net/temurin/releases/?version=21 |
| Maven | 3.9+ | https://maven.apache.org/download.cgi |
| PostgreSQL | 16.x | https://www.postgresql.org/download/ |
| Node.js | 20.x LTS | https://nodejs.org/ |
| Git | latest | https://git-scm.com/ |
| Docker Desktop (optional, for Option A) | latest | https://www.docker.com/products/docker-desktop/ |

Check your installs from a terminal:

```bash
java -version      # should print 21.x
mvn -version        # should show Java 21 as the runtime
node -version        # should print v20.x
psql --version       # should print 16.x
```

> **Windows users:** run these in PowerShell or a Command Prompt opened
> *after* installation, so the updated PATH is picked up. If `psql` isn't
> found, add PostgreSQL's `bin` folder (e.g.
> `C:\Program Files\PostgreSQL\16\bin`) to your PATH manually.

---

## 2. Project structure

```
udscms/
├── backend/                 Spring Boot API
│   ├── pom.xml
│   └── src/main/java/ke/university/udscms/...
│   └── src/main/resources/
│       ├── application.yml          # default (local) config
│       ├── application-prod.yml     # production overrides
│       └── db/migration/            # Flyway SQL migrations (schema + seed data)
├── frontend/                 React/Vite SPA
│   ├── package.json
│   └── src/...
├── docker-compose.yml         Postgres + backend + frontend + MailHog
├── .env.example               Copy to .env for Docker Compose
└── .github/workflows/ci-cd.yml
```

---

## 3. Option A — Run everything with Docker (fastest)

If you just want it running with minimal setup, skip straight to Docker
and come back to Option B later for day-to-day development in VS Code.

```bash
git clone <your-repo-url> udscms
cd udscms
cp .env.example .env
# Open .env and set a real JWT_SECRET (any long random string is fine for local use)
docker compose up --build
```

This starts:
- **PostgreSQL 16** on `localhost:5432` (Flyway migrations run automatically on backend startup)
- **Backend API** on `http://localhost:8080/api/v1`
- **Frontend** on `http://localhost`
- **MailHog** (captures outgoing emails for local testing) on `http://localhost:8025`

To stop everything: `docker compose down` (add `-v` to also delete the database volume).

---

## 4. Option B — Run manually in VS Code (recommended for development)

This is the setup you want if you're going to be editing code, debugging,
setting breakpoints, etc.

### 4.1 Install VS Code extensions

Open VS Code → Extensions (Ctrl+Shift+X / Cmd+Shift+X) → install:

- **Extension Pack for Java** (`vscjava.vscode-java-pack`) — includes the
  Java language server, debugger, and Maven support
- **Spring Boot Extension Pack** (`vmware.vscode-boot-dev-pack`) — adds a
  "Spring Boot Dashboard" so you can start/stop the app with one click
- **ESLint** (`dbaeumer.vscode-eslint`) — frontend linting
- **PostgreSQL** (`ms-ossdata.vscode-pgsql`) or **SQLTools + SQLTools
  PostgreSQL Driver** — lets you browse the database directly inside VS Code
  (optional but handy)

Then open the project root folder in VS Code:

```bash
code udscms
```

### 4.2 Install and set up PostgreSQL

**Windows:**
1. Run the installer from postgresql.org. When prompted, set a password
   for the `postgres` superuser — remember it, you'll need it once.
2. Keep the default port `5432`.
3. You can uncheck "Stack Builder" at the end.

**macOS:**
```bash
brew install postgresql@16
brew services start postgresql@16
```

**Linux (Debian/Ubuntu):**
```bash
sudo apt update
sudo apt install postgresql-16
sudo systemctl enable --now postgresql
```

Verify the server is running:
```bash
pg_isready
# should print: /tmp:5432 - accepting connections
```

### 4.3 Create the database and user

The application expects a database named `udscms` and a role
`udscms_app` with password `udscms_app` (these are just the local
defaults baked into `application.yml` — change them if you like, as long
as you update the config to match).

Open a terminal and connect as the superuser:

```bash
# Windows: use the "SQL Shell (psql)" app installed alongside PostgreSQL,
#          or run psql from PowerShell if it's on PATH.
# macOS/Linux:
psql -U postgres
```

Then run (paste all of this into the `psql` prompt):

```sql
CREATE ROLE udscms_app WITH LOGIN PASSWORD 'udscms_app';
CREATE DATABASE udscms OWNER udscms_app;
GRANT ALL PRIVILEGES ON DATABASE udscms TO udscms_app;
\q
```

That's it — you do **not** need to create any tables manually. Flyway
runs the migrations in `backend/src/main/resources/db/migration/`
automatically the first time the backend starts, creating all 14+ tables
and seeding the RBAC roles/permissions and a default administrator
account.

**Quick sanity check** that the role/database exist:
```bash
psql -U udscms_app -d udscms -h localhost -c "SELECT current_database(), current_user;"
# enter password: udscms_app when prompted
```

### 4.4 Configure the backend

The defaults in `backend/src/main/resources/application.yml` already
match the database you just created:

```yaml
spring:
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5433/udscms}
    username: ${DB_USERNAME:udscms_app}
    password: ${DB_PASSWORD:udscms_app}
```

You don't need to edit anything to run locally. If you used different
credentials in step 4.3, either:
- edit `application.yml` directly, **or**
- set environment variables before launch (`DB_URL`, `DB_USERNAME`,
  `DB_PASSWORD`) — see [Section 8](#8-environment-variable-reference).

Also check `udscms.security.jwt.secret` in the same file — the
placeholder value works fine for local development, but generate a real
random string before deploying anywhere shared.

### 4.5 Run the backend from VS Code

You have three options — pick whichever you like:

**Option 1 — Spring Boot Dashboard (easiest):**
1. Click the Spring icon in the Activity Bar (left sidebar).
2. Find `udscms` under "Local Apps".
3. Click the play icon next to it.
4. Output appears in the "Boot App" terminal tab.

**Option 2 — Run/Debug via the Java entry point:**
1. Open `backend/src/main/java/ke/university/udscms/UdscmsApplication.java`.
2. VS Code shows a small "Run | Debug" link above the `main` method —
   click **Debug** if you want breakpoints to work, or **Run** otherwise.

**Option 3 — Terminal (works everywhere, including if extensions misbehave):**
```bash
cd backend
mvn spring-boot:run
```

On first startup you should see log lines like:
```
Flyway ... Successfully applied 2 migrations to schema "public"
...
Tomcat started on port 8080 (http) with context path '/api/v1'
Started UdscmsApplication in X.XXX seconds
```

If Maven can't resolve dependencies the very first time, make sure you
have internet access to Maven Central — VS Code's Java extension will
download everything into your local `~/.m2` repository automatically.

### 4.6 Verify the backend is running

```bash
curl http://localhost:8080/api/v1/actuator/health
# {"status":"UP"}
```

Or open `http://localhost:8080/api/v1/docs/swagger-ui.html` in a browser
to explore/try the REST API interactively.

### 4.7 Run the frontend from VS Code

Open a **second** integrated terminal in VS Code (Ctrl+backtick, then
click the `+`), so the backend keeps running in the first one:

```bash
cd frontend
npm install
npm run dev
```

Vite will print a local URL, typically `http://localhost:5173`. Open it
in your browser — the dev server automatically proxies `/api` requests
to `http://localhost:8080` (configured in `frontend/vite.config.ts`), so
no CORS setup is needed for local development.

---

## 5. Default login

The V2 Flyway migration seeds one administrator account so you can log
in immediately:

| Field | Value |
|---|---|
| Username | `admin` |
| Password | `ChangeMe!12345` |

**Change this password immediately** after your first login — it's
public in this repository's migration files. In a real deployment,
rotate it before anyone else can reach the system (see
`backend/src/main/resources/db/migration/V2__seed_reference_data.sql`).

Every other account (students, department officers, finance officers,
registrar, auditors) is created afterwards through the Administration →
User Management screen (or the `POST /users` API), or in the student's
case, automatically when their record is imported via Excel.

---

## 6. Running tests

```bash
cd backend
mvn clean verify
```

This runs:
- **Unit tests** (JUnit 5 + Mockito) — e.g. `AuthenticationServiceTest`,
  `WorkflowEngineServiceTest` — no database required.
- **Integration tests** (Testcontainers) — e.g.
  `SchemaMigrationIntegrationTest` — this spins up a **temporary**
  PostgreSQL 16 container automatically to verify the Flyway migrations
  apply cleanly. This means **Docker must be running** on your machine
  for the integration tests to pass, even though you're not using Docker
  Compose for the main app. If Docker isn't available, run
  `mvn test` instead of `mvn verify` to skip the Testcontainers-based
  integration tests.

---

## 7. Common problems & fixes

**"Connection refused" connecting to PostgreSQL**
→ The server isn't running. macOS: `brew services start postgresql@16`.
Linux: `sudo systemctl start postgresql`. Windows: check the
"postgresql-x64-16" service is running in Services (`services.msc`).

**"FATAL: password authentication failed for user udscms_app"**
→ Re-run the `CREATE ROLE` statement from step 4.3, or double check
`DB_USERNAME`/`DB_PASSWORD` match what you created.

**"FATAL: database udscms does not exist"**
→ You skipped `CREATE DATABASE udscms OWNER udscms_app;` — run it via
`psql -U postgres`.

**Flyway error: "Schema history table ... has a failed migration"**
→ Something failed mid-migration on a previous attempt. Easiest local
fix: drop and recreate the database (`DROP DATABASE udscms;` then redo
step 4.3) and restart the backend so Flyway starts clean.

**Port 8080 or 5432 already in use**
→ Something else is using that port. Either stop it, or override:
backend port via `SERVER_PORT` env var; Postgres port by changing your
install's config (or `DB_URL` if connecting to a non-default port).

**Maven can't download dependencies / build hangs**
→ Check your internet connection and that no corporate proxy/firewall is
blocking `repo.maven.apache.org`. If you're behind a proxy, configure it
in `~/.m2/settings.xml`.

**Frontend shows a blank page / network errors in the browser console**
→ Confirm the backend is actually up (`curl .../actuator/health`) and
that `npm run dev` is proxying to the right port — check
`frontend/vite.config.ts`.

---

## 8. Environment variable reference

These override the defaults in `application.yml` — set them in your
shell, an `.env` file (for Docker Compose), or VS Code's `launch.json`
before starting the backend.

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/udscms` | JDBC connection string |
| `DB_USERNAME` | `udscms_app` | Database role |
| `DB_PASSWORD` | `udscms_app` | Database role password |
| `JWT_SECRET` | (placeholder, change it) | HMAC signing key for JWTs — must be a long random string |
| `SERVER_PORT` | `8080` | Backend HTTP port |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Comma-separated list of allowed frontend origins |
| `SMTP_HOST` / `SMTP_PORT` | `localhost` / `1025` | Outgoing mail server (point at MailHog locally) |
| `CERTIFICATE_STORAGE_PATH` | `./storage/certificates` | Where generated clearance certificate PDFs are saved |

Example — running the backend on a different port with a custom secret:

```bash
# macOS/Linux
export SERVER_PORT=9090
export JWT_SECRET=$(openssl rand -base64 48)
mvn spring-boot:run

# Windows PowerShell
$env:SERVER_PORT="9090"
$env:JWT_SECRET="some-long-random-string"
mvn spring-boot:run
```
