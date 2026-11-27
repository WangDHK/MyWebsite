# Ops docs

| Doc | Purpose |
|-----|---------|
| [local-setup.md](./local-setup.md) | IDE vs Docker ports, proxy troubleshooting |
| [docker.md](./docker.md) | `docker compose` local stack |
| [server-deploy.md](./server-deploy.md) | **Ubuntu VPS deploy, HTTPS edge, release habit** |
| [云部署步骤讲解.md](./云部署步骤讲解.md) | 中文：各步骤的作用与原理 |
| [caddy.Caddyfile.example](./caddy.Caddyfile.example) | Host Caddy TLS reverse proxy sample |
| [backup.md](./backup.md) | MySQL dump / restore (Windows + Linux) |
| [delivery-checklist.md](./delivery-checklist.md) | Acceptance checklist |

## Scripts

| Script | Purpose |
|--------|---------|
| [`scripts/deploy.sh`](../../scripts/deploy.sh) | Server: `git pull` + `docker compose up -d --build` + health check |
| [`scripts/backup-mysql.sh`](../../scripts/backup-mysql.sh) | Linux mysqldump (+ gzip) |
| [`scripts/backup-mysql.ps1`](../../scripts/backup-mysql.ps1) | Windows mysqldump |
