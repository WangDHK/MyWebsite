# Architecture (Phase 1)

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
- API boundary uses DTO records (e.g. `DemoItemResponse`)

## Current vertical slice

`GET /api/demo-items` returns active rows from `demo_item`.

This proves the full stack path before real business modules (navigation, projects, etc.).

## Explicit non-goals (Phase 1)

Redis, Nginx, Docker orchestration, auth/RBAC, GraphQL, microservices.
