# Jasper Platform

Long-lived personal web platform (Vue 3 + Spring Boot + MySQL).

## Requirements

- Node.js 22+ / 24+
- JDK 17+
- Maven (or use `mvnw.cmd`)
- MySQL 8+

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
On first boot, JPA `ddl-auto=update` creates tables and seeds two demo rows.

## Start backend

```bash
cd backend/demo
mvnw.cmd spring-boot:run
```

Checks:

```bash
curl http://localhost:8080/api/health
curl http://localhost:8080/api/demo-items
```

## Start frontend

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`. API calls use `/api` and are proxied to `8080`.

## Phase 1 verification path

```
Browser → Vue (TS) → Axios → /api/demo-items
  → Controller → Service → Repository → MySQL → JSON → UI
```
