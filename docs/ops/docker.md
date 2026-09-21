# Docker local stack (O1)

Bring up MySQL + Spring Boot + Nginx (Vue `dist` + `/api` reverse proxy) with one command.

For IDE ports, proxy issues, and diagnosis, also read [local-setup.md](./local-setup.md).

## Prerequisites

- Docker Desktop (or Docker Engine + Compose plugin)
- Free host port for HTTP (default **8088**; override with `HTTP_PORT`)

## Quick start

```bash
cp .env.example .env
# edit MYSQL_ROOT_PASSWORD / JWT_SECRET / ADMIN_PASSWORD

docker compose up -d --build
```

Open **http://127.0.0.1:8088** (recommended) or `http://localhost:8088`.

If the browser refuses `localhost` but `127.0.0.1` works, bypass your system proxy for local addresses — see [local-setup.md](./local-setup.md#proxy--localhost-refused-common-on-windows).

Checks:

```bash
curl http://127.0.0.1:8088/api/health
curl http://127.0.0.1:8088/api/navigation
```

Logs:

```bash
docker compose logs -f backend
docker compose logs -f nginx
docker compose logs -f mysql
```

Stop:

```bash
docker compose down
```

Data volume (`mysql_data`) is kept. Remove it only when you intentionally want a blank database:

```bash
docker compose down -v
```

## Services

| Service | Role | Notes |
|---------|------|--------|
| `mysql` | MySQL 8.4 | Internal network only; named volume `mysql_data` |
| `backend` | Spring Boot jar | Waits until MySQL is healthy |
| `nginx` | Static UI + `/api` proxy | Published as `${HTTP_PORT}:80` (host default 8088) |

## Local IDE vs Docker

- Day-to-day coding: keep using Vite `:5173` + `mvnw spring-boot:run` against a local MySQL.
- Docker stack: production-like smoke path (`docker compose up`).

Do not point both a local backend and the Compose backend at the same published MySQL port unless you know what you are doing. Compose does **not** publish `3306` by default.

## Common failures

| Symptom | Likely cause | Fix |
|---------|--------------|-----|
| Backend restarts, DB connection errors | MySQL not ready | Compose already waits on healthcheck; check `docker compose logs mysql` |
| `bind: address already in use` | Host port taken | Set another `HTTP_PORT` in `.env` |
| Site loads, `/api/*` is 502 | Backend still starting | Wait / `docker compose logs backend` |
| Login fails after recreate | Volume wiped or admin password changed | Use `.env` values; re-seed happens on empty DB |
| Browser refuses `localhost`, curl to `127.0.0.1` OK | System proxy (Clash etc.) | Bypass localhost / use `127.0.0.1` — [local-setup.md](./local-setup.md) |

## Backup

See [backup.md](./backup.md) and `scripts/backup-mysql.ps1`.

## Security notes (local)

- `.env` is gitignored; only `.env.example` is committed.
- Change `MYSQL_ROOT_PASSWORD`, `JWT_SECRET` (≥32 chars), and `ADMIN_PASSWORD` before any shared/remote use.
- Do not publish MySQL `3306` to the public internet.
