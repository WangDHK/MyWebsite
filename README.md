# Jasper Platform

Long-lived personal web platform: **Vue 3 + Spring Boot + MySQL**, with JWT admin, Docker Compose local stack, and a Desk dashboard.

Visibility model: **public read / login to edit**. Guests can browse content; writes and `/*/admin` require JWT.

## What’s included

| Area | Routes / notes |
|------|----------------|
| Home | `/` brand landing (About-powered) |
| Desk | `/desk` identity, work days, calendar UI, recent notes, shortcuts, coming-soon slots |
| Content | Navigation, Projects, Resources, Share, Bookmarks, Notes (+ Markdown detail) |
| About | `/about` public profile; `/about/admin` edit |
| Tools | `/tools` — timestamp + JSON formatter (client-side only) |
| Admin | `/admin` hub → module admin pages (trash/restore where applicable) |
| Ops | Docker Compose (MySQL + jar + Nginx), backup script |

Architecture: [`docs/architecture/architecture.md`](docs/architecture/architecture.md)  
UI / Desk rules: [`docs/plan/11-界面与Desk要求.md`](docs/plan/11-界面与Desk要求.md)  
**Acceptance checklist:** [`docs/ops/delivery-checklist.md`](docs/ops/delivery-checklist.md)

## Requirements

- Node.js 22+ / 24+
- JDK 17+
- Maven Wrapper (`mvnw` / `mvnw.cmd`)
- MySQL 8+ (IDE mode)
- Docker Desktop (optional Compose stack)

## Quick start — IDE (daily development)

### 1. Database

```sql
CREATE DATABASE jasper_platform CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Defaults (override with env):

| Variable | Default |
|----------|---------|
| `DB_URL` | `jdbc:mysql://localhost:3306/jasper_platform?...` |
| `DB_USERNAME` | `root` |
| `DB_PASSWORD` | `123456` |

Schema reference: `docs/sql/schema.sql`.  
On first boot, JPA `ddl-auto=update` creates tables and seeds sample data.

### 2. Backend

```bash
cd backend/demo
./mvnw spring-boot:run
# Windows: .\mvnw.cmd spring-boot:run
```

```bash
curl http://localhost:8080/api/health
curl http://localhost:8080/api/navigation
```

### 3. Frontend

```bash
cd frontend
npm install
npm run dev
```

Open **http://localhost:5173** (Vite proxies `/api` → `8080`).

## Quick start — Docker

```bash
cp .env.example .env
# edit MYSQL_ROOT_PASSWORD / JWT_SECRET / ADMIN_PASSWORD

docker compose up -d --build
```

Open **http://127.0.0.1:8088** (default `HTTP_PORT`; prefer `127.0.0.1` if a system proxy breaks `localhost`).

```bash
curl http://127.0.0.1:8088/api/health
```

Ops details:

- [`docs/ops/local-setup.md`](docs/ops/local-setup.md) — ports, proxy troubleshooting  
- [`docs/ops/docker.md`](docs/ops/docker.md) — Compose services  
- [`docs/ops/server-deploy.md`](docs/ops/server-deploy.md) — Ubuntu VPS, HTTPS, `deploy.sh` release habit  
- [`docs/ops/backup.md`](docs/ops/backup.md) — MySQL dump / restore (Windows + Linux)  

## Auth (JWT)

| Item | Dev default (IDE `application.yml`) | Docker `.env.example` |
|------|--------------------------------------|------------------------|
| Username | `admin` | `ADMIN_USERNAME` (default `admin`) |
| Password | `123456` | `ADMIN_PASSWORD` |
| JWT secret | `JWT_SECRET` (≥32 chars) | same |

Change secrets before any shared / remote use.

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"admin\",\"password\":\"123456\"}"
```

Then open `/admin` or any `/*/admin` page.

## Docs map

| Doc | Purpose |
|-----|---------|
| [`docs/plan/项目要求.md`](docs/plan/项目要求.md) | Engineering rules |
| [`docs/plan/11-界面与Desk要求.md`](docs/plan/11-界面与Desk要求.md) | UI / Desk decisions |
| [`docs/architecture/architecture.md`](docs/architecture/architecture.md) | Modules & APIs |
| [`docs/architecture/directory-structure.md`](docs/architecture/directory-structure.md) | Directory map — what lives where & why |
| [`docs/ops/delivery-checklist.md`](docs/ops/delivery-checklist.md) | What “done” means right now |
| [`docs/ops/`](docs/ops/) | Local / Docker / backup |
