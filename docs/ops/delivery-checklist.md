# Delivery checklist (current milestone)

Use this after clone / reboot / demo. For Ubuntu VPS + HTTPS + release habit, follow [server-deploy.md](./server-deploy.md).

## A. Run modes

### IDE mode

- [ ] MySQL has database `jasper_platform`
- [ ] Backend: `cd backend/demo && ./mvnw spring-boot:run` (Windows: `.\mvnw.cmd`)
- [ ] `curl http://localhost:8080/api/health` → `{"status":"ok"}`
- [ ] Frontend: `cd frontend && npm run dev`
- [ ] Browser: http://localhost:5173

### Docker mode

- [ ] `cp .env.example .env` and set passwords / `JWT_SECRET`
- [ ] `docker compose up -d --build`
- [ ] `docker compose ps` → mysql / backend / nginx healthy
- [ ] Browser: http://127.0.0.1:8088 (not necessarily port 80)
- [ ] `curl http://127.0.0.1:8088/api/health` → ok  
- [ ] If browser fails on `localhost` but curl works: bypass system proxy (see [local-setup.md](./local-setup.md))

## B. Public browse (no login)

- [ ] `/` — brand landing from About API; CTA to Desk / About
- [ ] `/desk` — Identity, Work days, Calendar UI, Recent notes, Shortcuts, Coming soon
- [ ] `/navigation` — categories + links; search works
- [ ] `/projects`, `/resources`, `/share`, `/bookmarks` — lists open; external links work
- [ ] `/notes` → open a note detail (Markdown renders)
- [ ] `/about` — profile readable
- [ ] `/tools` → Timestamp + JSON formatter work offline (no backend write)
- [ ] Anonymous users do **not** see “管理…” edit links

## C. Admin write (login required)

- [ ] `/login` with admin credentials
- [ ] `/admin` hub lists module admin entries
- [ ] At least one module: create / edit / soft-delete / restore from trash
- [ ] `/about/admin` can change display name / work start date
- [ ] Logout; public pages still readable; admin routes redirect to login

## D. Visibility rule

- [ ] Guest can read content pages and Desk
- [ ] Guest cannot open `/admin` or `/*/admin`
- [ ] There is **no** “Desk private mode” product switch

## E. Ops hygiene

- [ ] `.env` is not committed (only `.env.example`)
- [ ] `.\scripts\backup-mysql.ps1` (Windows) or `./scripts/backup-mysql.sh` (Linux) produces a file under `backups/` (gitignored)
- [ ] Optional: `docker compose down` keeps volume; `down -v` wipes DB (know the difference)
- [ ] Cloud (when deployed): [server-deploy.md](./server-deploy.md) first-boot + HTTPS + `./scripts/deploy.sh` smoke

## F. Docs present

- [ ] Root [README.md](../../README.md) matches how you actually start the app
- [ ] [architecture.md](../architecture/architecture.md) lists current modules
- [ ] [11-界面与Desk要求.md](../plan/11-界面与Desk要求.md) matches shell + Desk behavior

## Cloud deploy (ops O2) — when you have a VPS

- [ ] [server-deploy.md](./server-deploy.md) §1–2: Docker installed, repo cloned, production `.env`, `compose up` healthy
- [ ] §3: domain + HTTPS (Caddy or Nginx+Certbot) → `https://your.domain/api/health`
- [ ] §4: cron backup + one restore drill
- [ ] §5: feature release via `./scripts/deploy.sh`

## Explicitly out of scope (this milestone)

- Real calendar events API
- Quick capture backend
- CI/CD pipeline (SSH + `deploy.sh` is enough for now)
- Redis / multi-tenant RBAC

When those are needed, extend the plan docs first, then implement.
