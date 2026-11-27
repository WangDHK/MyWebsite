# Architecture (Phase 1)

> **Directory map (where files live & why):** [directory-structure.md](./directory-structure.md)

## Tech stack

- Frontend: Vue 3, TypeScript (strict), Vite, Vue Router, Pinia, Axios, Tailwind CSS
- Backend: Java 17, Spring Boot 4, Spring Web, Spring Data JPA, MySQL, Maven
- Package: `com.jasper.platform`

## System shape

```
Browser
  → Vue 3 frontend (Vite :5173 in dev)
  → HTTP REST (/api/*)
  → Spring Boot (:8080)
  → MySQL (jasper_platform)
```

## Module notes

- Frontend business UI starts under `frontend/src/modules/`
- Shared API clients live in `frontend/src/services/`
- Shared types live in `frontend/src/types/`
- Backend follows Controller → Service → Repository → Entity
- API boundary uses DTO records

## Current modules

### Health

`GET /api/health` → `{ "status": "ok" }` (anonymous)

> Early Phase-1 `demo_item` / `GET /api/demo-items` was removed. Existing databases may still have an unused `demo_item` table; drop it manually if desired (`DROP TABLE demo_item;`).

### Home

- Frontend route: `/` with `meta.bare: true` — **no AppShell**; full-viewport glassmorphism landing
- Own top nav (curated: Home / Desk / Navigation / Projects / Notes / Tools / About) + hero + glass side panel + bottom cards (Desk / Projects / Navigation / Notes / Tools)
- Wired APIs: `GET /api/about` (brand / headline), `GET /api/projects` (side panel list + optional Projects card cover); failures fall back to local defaults
- Still placeholder (no backend): quote, search, theme toggle, background CMS, landing menu CMS, project sub-status
- Content pages: slim topbar + sidebar (`AppShell`) with shared glass tokens (`main.css` `--glass-*`, `glass-surface`, glass `surface-card`); same dark-violet atmosphere as landing
- Theme: `dark` / `light` via `document.documentElement.dataset.theme` + CSS variables; `composables/useTheme.ts` + `ThemeToggle`; persists in `localStorage` (`jasper-theme`); defaults to system preference
- Nav config: `frontend/src/config/nav.ts`
- Personal dashboard route: `/desk` (widgets per `docs/plan/11-界面与Desk要求.md`)

### Navigation

- Tables: `nav_category`, `navigation`
- Public API: `GET /api/navigation` → category tree with nested active links
- Link write API (JWT required):
  - `GET /api/navigation/{id}`
  - `POST /api/navigation`
  - `PUT /api/navigation/{id}`
  - `DELETE /api/navigation/{id}` (soft delete → `INACTIVE`)
- Category write API (JWT required):
  - `GET /api/nav-categories`
  - `GET /api/nav-categories/{id}`
  - `POST /api/nav-categories`
  - `PUT /api/nav-categories/{id}`
  - `DELETE /api/nav-categories/{id}` (soft delete; blocked if active links remain)
- Auth (JWT):
  - `POST /api/auth/login`
  - `GET /api/auth/me`
  - Public anonymous: `GET /api/navigation`, `GET /api/projects`, `GET /api/resources`, `GET /api/shares`, `GET /api/bookmarks`, `GET /api/notes`, `GET /api/notes/by-slug/**`, `GET /api/about`, `GET /api/health`
- Trash / restore (JWT required):
  - `GET /api/navigation/trash`
  - `POST /api/navigation/{id}/restore` (category must be ACTIVE)
  - `GET /api/nav-categories/trash`
  - `POST /api/nav-categories/{id}/restore`
- Frontend routes: `/navigation`, `/navigation/admin` (auth), `/login`
- Public page: client-side search by link name/description
- Seeds:
  - `NavigationDataInitializer` — empty-DB demo categories（常用 / 开发 / 学习）
  - `MediaNavigationDataInitializer` — idempotent by category name；来自 `docs/新闻媒体.md` 的细分分类（新闻、财经、科技、社区、AI、文档、学术、安全、Crypto、设计灵感、图片、图标、插画、字体、UI、动画、3D、背景、Mockup）；不覆盖已有分类；同分类同 URL 不重复插入

### Projects (P3 trash / restore)

- Table: `project`
- Public API: `GET /api/projects` → active projects ordered by sort
- Admin APIs (JWT required):
  - `GET /api/projects/{id}`
  - `POST /api/projects`
  - `PUT /api/projects/{id}`
  - `DELETE /api/projects/{id}` → soft delete (`INACTIVE`)
  - `GET /api/projects/trash`
  - `POST /api/projects/{id}/restore`
- Frontend routes: `/projects`, `/projects/admin` (auth, includes trash)
- Seeded sample projects on first boot

### Resources (P3 trash / restore)

- Table: `tech_resource` (entity `TechResource` to avoid Spring `Resource` clash)
- Public API: `GET /api/resources` → active resources ordered by sort
- Admin APIs (JWT required):
  - `GET /api/resources/{id}`
  - `POST /api/resources`
  - `PUT /api/resources/{id}`
  - `DELETE /api/resources/{id}` → soft delete (`INACTIVE`)
  - `GET /api/resources/trash`
  - `POST /api/resources/{id}/restore`
- Fields: title, summary, url, category (string), sort, status
- Frontend routes: `/resources`, `/resources/admin` (auth, includes trash)
- Seeded sample resources on first boot

### Share (P3 trash / restore)

- Table: `share_item` (entity `ShareItem`)
- Public API: `GET /api/shares` → active shares ordered by sort
- Admin APIs (JWT required):
  - `GET /api/shares/{id}`
  - `POST /api/shares`
  - `PUT /api/shares/{id}`
  - `DELETE /api/shares/{id}` → soft delete (`INACTIVE`)
  - `GET /api/shares/trash`
  - `POST /api/shares/{id}/restore`
- Fields: title, summary, url, source, sort, status
- Frontend routes: `/share`, `/share/admin` (auth, includes trash)
- Seeded sample shares on first boot

### Bookmarks (trash / restore)

- Table: `bookmark` (entity `Bookmark`)
- Public API: `GET /api/bookmarks` → active bookmarks ordered by sort
- Admin APIs (JWT required):
  - `GET /api/bookmarks/{id}`
  - `POST /api/bookmarks`
  - `PUT /api/bookmarks/{id}`
  - `DELETE /api/bookmarks/{id}` → soft delete (`INACTIVE`)
  - `GET /api/bookmarks/trash`
  - `POST /api/bookmarks/{id}/restore`
- Fields: title, summary, url (required), category (string), sort, status
- Frontend routes: `/bookmarks`, `/bookmarks/admin` (auth, includes trash)
- Public page: client-side search by title/summary/category/url
- Seeded sample bookmarks on first boot
- Listed in sidebar, Desk shortcuts, and `/admin` hub

### Notes (P5 markdown rendering)

- Table: `note` (includes `body` TEXT, stored as Markdown source)
- Public API:
  - `GET /api/notes` → active notes ordered by sort
  - `GET /api/notes/by-slug/{slug}` → active note detail (anonymous)
- Admin APIs (JWT required):
  - `GET /api/notes/{id}`
  - `POST /api/notes`
  - `PUT /api/notes/{id}`
  - `DELETE /api/notes/{id}` → soft delete (`INACTIVE`)
  - `GET /api/notes/trash`
  - `POST /api/notes/{id}/restore`
- Fields: title, summary, slug (unique, kebab-case), body (Markdown), sort, status
- Frontend routes: `/notes`, `/notes/:slug`, `/notes/admin` (auth, includes trash)
- Detail page renders Markdown with `marked` + `DOMPurify`
- Seeded sample notes on first boot; existing seed rows backfill body if empty

### Admin hub

- Frontend route: `/admin` (JWT / route guard)
- Single top-nav **Admin** entry replaces per-module admin links
- Hub lists Navigation / Projects / Resources / Share / Bookmarks / Notes / About management pages
- Module admin URLs (`/*/admin`) remain valid deep links
- Login default redirect: `/admin`

### About

- Table: `about_profile` (single-row profile)
- Public API: `GET /api/about`
- Admin API (JWT): `PUT /api/about`
- Fields: displayName, headline, bio, githubUrl, email, workStartDate
- Frontend routes: `/about`, `/about/admin` (auth)
- Seeded default profile on first boot; existing rows backfill workStartDate if null
- Listed in `/admin` hub
- Work-day start is edited on `/about/admin`
- Visibility model: public read for all content pages including Desk; JWT required only for writes/admin

### Tools

- Frontend routes: `/tools`, `/tools/timestamp`, `/tools/json`, `/tools/position-sizing`, `/tools/purchase-order-ocr`
- Most utilities are pure client-side; purchase-order OCR calls authenticated backend
- Position Sizing Lab: calc in `modules/tools/utils/positionSizing.ts`; UI state persisted in `localStorage`
- Purchase order OCR: upload/edit/WeChat text on frontend; `POST /api/tools/purchase-orders/ocr` (JWT) proxies DashScope multimodal (`qwen3.8-flash` via `PURCHASE_OCR_*` / `DASHSCOPE_API_KEY`; default Beijing base URL)
- Catalog: `frontend/src/modules/tools/config/toolsCatalog.ts`
- Listed in sidebar and Desk module shortcuts

### Desk

- Frontend route: `/desk` (anonymous OK)
- Widgets: Identity, Work days, Calendar UI (no events), Recent notes (top N from `GET /api/notes`), Module shortcuts
- Coming soon placeholders: Tools / Calendar events / Quick capture (dashed cards; no routes yet)
- Requirements: `docs/plan/11-界面与Desk要求.md` (V2 + V3 desk slice)

## Local Docker stack (O1)

- Compose file: `docker-compose.yml` (repo root)
- Services: `mysql` → `backend` → `nginx` (static `dist` + reverse proxy `/api` → backend:8080)
- Secrets via `.env` (see `.env.example`); volume `mysql_data` persists DB
- Default published HTTP port: **8088** (`HTTP_PORT`)
- Ops notes: `docs/ops/` (`local-setup.md`, `docker.md`, `server-deploy.md`, `backup.md`, `delivery-checklist.md`)
- Backup helper: `scripts/backup-mysql.ps1`
- Root README + delivery checklist describe the current shippable milestone

## Explicit non-goals (current stage)

Redis, Kubernetes, full Docker Swarm / multi-host orchestration, full RBAC, GraphQL, microservices.
Hosted Nginx outside Compose and HTTPS are later ops steps.
