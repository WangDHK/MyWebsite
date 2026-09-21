# Local setup (O0)

How to run the platform on your machine for day-to-day development, and how to tell **IDE mode** from **Docker mode**.

## Ports cheat sheet

| Mode | Service | URL / port | Health check |
|------|---------|------------|--------------|
| IDE | Vite frontend | http://localhost:5173 | Browser |
| IDE | Spring Boot | http://localhost:8080 | `GET /api/health` |
| IDE | MySQL (host) | localhost:3306 | Login / `SHOW DATABASES` |
| Docker | Nginx (site) | http://127.0.0.1:8088 | Browser + `GET /api/health` |
| Docker | MySQL | *not published* (container network only) | `docker compose ps` |

Default Docker HTTP port is **8088** (see `.env` / `HTTP_PORT`) to reduce clashes with Windows reserved port 80 and system proxies.

## IDE mode (daily coding)

### 1. MySQL

Create the database once:

```sql
CREATE DATABASE jasper_platform CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Defaults (override with env): `root` / `123456` — see `backend/demo/src/main/resources/application.yml`.

### 2. Backend

```powershell
cd backend\demo
.\mvnw.cmd spring-boot:run
```

```powershell
curl http://localhost:8080/api/health
```

### 3. Frontend

```powershell
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 — Vite proxies `/api` → `8080`.

Admin: `/login` → `/admin` (or module `/*/admin`).

## Docker mode (stack smoke)

See [docker.md](./docker.md).

```powershell
cp .env.example .env
docker compose up -d --build
```

Open http://127.0.0.1:8088 (or whatever `HTTP_PORT` you set).

## Proxy / “localhost refused” (common on Windows)

**Symptom:** `docker compose ps` shows nginx healthy, `curl http://127.0.0.1:8088/api/health` works, but the browser shows “拒绝访问 / connection refused” for `http://localhost`.

**Cause:** System / app proxies (Clash, Surge, etc., often using `198.18.x.x` fake-IP) intercept `localhost` and break the request. This is **not** a Compose failure.

**Fix (pick one):**

1. Prefer **http://127.0.0.1:8088** over `localhost` when testing Docker.
2. In the proxy app, add bypass / DIRECT for `localhost`, `127.0.0.1`, `::1`.
3. Temporarily disable the system proxy and retry.
4. Use `http://`, never `https://`, unless you have terminated TLS yourself.

## Quick diagnosis commands

```powershell
docker compose ps
docker compose logs --tail 50 nginx
docker compose logs --tail 50 backend
curl.exe http://127.0.0.1:8088/api/health
netstat -ano | findstr ":8088"
```

| Result | Meaning |
|--------|---------|
| Containers healthy, curl OK, browser fails on localhost | Proxy / DNS — use 127.0.0.1 or bypass list |
| `bind: address already in use` | Change `HTTP_PORT` in `.env`, then `docker compose up -d` |
| curl 502 on `/api/*` | Backend still starting — wait / check backend logs |

## Related docs

- [docker.md](./docker.md) — Compose stack
- [backup.md](./backup.md) — MySQL dump / restore
- Root [README.md](../../README.md) — install overview
