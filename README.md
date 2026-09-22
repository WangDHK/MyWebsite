# Jasper Platform

Long-lived personal web platform (Vue 3 + Spring Boot + MySQL).

## Requirements

- Node.js 22+ / 24+
- JDK 17+
- Maven (or use `mvnw.cmd`)
- MySQL 8+
- Docker Desktop (optional, for the Compose stack)

## Docker (local stack)

One-command MySQL + backend + Nginx (built frontend + `/api` proxy):

```bash
cp .env.example .env
docker compose up -d --build
```

Open **http://127.0.0.1:8088** (default `HTTP_PORT`).

Ops docs:

- [`docs/ops/local-setup.md`](docs/ops/local-setup.md) — IDE vs Docker, proxy troubleshooting  
- [`docs/ops/docker.md`](docs/ops/docker.md) — Compose details  
- [`docs/ops/backup.md`](docs/ops/backup.md) — MySQL dump / restore  

## Database setup

```sql
CREATE DATABASE jasper_platform CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Default connection (override with env vars):

| Variable | Default |
|----------|---------|
| `DB_URL` | `jdbc:mysql://localhost:3306/jasper_platform?...` |
| `DB_USERNAME` | `root` |
| `DB_PASSWORD` | `123456` |

Schema reference: `docs/sql/schema.sql`  
On first boot, JPA `ddl-auto=update` creates tables and seeds navigation/admin/module sample data.

## Auth (JWT)

| Item | Dev default |
|------|-------------|
| Username | `admin` |
| Password | `123456` |
| JWT secret | `JWT_SECRET` env (see `application.yml`) |

Change password and JWT secret before production.

Login:

```bash
curl -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d "{\"username\":\"admin\",\"password\":\"123456\"}"
```

## Start backend

```bash
cd backend/demo
mvnw.cmd spring-boot:run
```

Checks:

```bash
curl http://localhost:8080/api/health
curl http://localhost:8080/api/navigation
```

## Start frontend

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`. API calls use `/api` and are proxied to `8080`.

Admin: `/login` → `/navigation/admin`
