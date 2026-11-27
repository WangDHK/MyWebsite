# Cloud server deploy (O2)

Bring the existing Docker Compose stack onto an Ubuntu VPS, put HTTPS in front, and publish new features with `git pull` + rebuild.

**中文原理讲解（为什么要这些步骤）**：[云部署步骤讲解.md](./云部署步骤讲解.md)

Local Docker smoke remains [docker.md](./docker.md). MySQL dump/restore details: [backup.md](./backup.md).

## Architecture on the VPS

```text
Internet → :443 Caddy/Nginx (TLS) → 127.0.0.1:8088 (compose nginx)
                                      ├─ static Vue dist
                                      └─ /api → backend:8080 → mysql volume
```

Compose keeps publishing only the app HTTP port on loopback (or a host port). The host reverse proxy owns 80/443 and certificates.

Default install path used below: `/opt/mywebsite`.

---

## 1. Prepare the VPS

### 1.1 Machine

- Ubuntu LTS (22.04 / 24.04)
- ≥ 2 vCPU / 2 GB RAM / 40 GB disk (2 GB is tight while building images)
- Cloud security group / firewall: **22, 80, 443** only. **Do not** open 3306.

### 1.2 SSH

On your laptop (PowerShell / Git Bash):

```bash
ssh-keygen -t ed25519 -C "mywebsite-deploy" -f ~/.ssh/mywebsite_ed25519
ssh-copy-id -i ~/.ssh/mywebsite_ed25519.pub user@YOUR_SERVER_IP
ssh -i ~/.ssh/mywebsite_ed25519 user@YOUR_SERVER_IP
```

Prefer key login; disable password SSH after keys work (`PasswordAuthentication no` in `/etc/ssh/sshd_config`, then `sudo systemctl reload ssh`).

### 1.3 Docker Engine + Compose plugin

```bash
sudo apt-get update
sudo apt-get install -y ca-certificates curl git
sudo install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg | sudo gpg --dearmor -o /etc/apt/keyrings/docker.gpg
sudo chmod a+r /etc/apt/keyrings/docker.gpg

echo \
  "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] https://download.docker.com/linux/ubuntu \
  $(. /etc/os-release && echo \"$VERSION_CODENAME\") stable" | \
  sudo tee /etc/apt/sources.list.d/docker.list > /dev/null

sudo apt-get update
sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-compose-plugin
sudo usermod -aG docker "$USER"
# log out and back in so the docker group applies
docker version
docker compose version
```

### 1.4 App directory

```bash
sudo mkdir -p /opt/mywebsite
sudo chown "$USER:$USER" /opt/mywebsite
```

Checklist: SSH works, Docker works, `/opt/mywebsite` writable, ports 22/80/443 open, 3306 closed.

---

## 2. First deploy

### 2.1 Clone

```bash
git clone <YOUR_PRIVATE_REPO_URL> /opt/mywebsite
cd /opt/mywebsite
```

Use a deploy key or HTTPS token with **read** access to a private repo.

### 2.2 Production `.env`

```bash
cp .env.example .env
chmod 600 .env
nano .env
```

Set at least:

| Variable | Guidance |
|----------|----------|
| `MYSQL_ROOT_PASSWORD` | Long random password |
| `JWT_SECRET` | ≥ 32 random chars |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD` | Strong admin password (not `123456`) |
| `HTTP_PORT` | `8088` when using host TLS proxy (recommended) |
| `PURCHASE_OCR_API_KEY` | DashScope key for purchase-order OCR |
| `PURCHASE_OCR_BASE_URL` / `PURCHASE_OCR_MODEL` | Keep defaults unless you change region/model |
| `TOOLS_UPLOAD_DIR` / `TOOLS_UPLOAD_RETENTION_HOURS` | Optional; public tool uploads (OCR) are deleted after use and purged within 24h by default |

Do **not** commit `.env`. Do **not** copy a laptop `.env` that used weak defaults without rotating secrets. If a key ever leaked in chat/logs, rotate it before production use.

**Tools are public** (`/api/tools/**` needs no JWT). Guest OCR results are not stored in MySQL; only admin CMS content is persisted.

Bind Compose nginx to loopback only (recommended) by changing the published port mapping later if needed; for a first bring-up, `HTTP_PORT=8088` on the host is fine, then put Caddy on 80/443.

### 2.3 Start

```bash
cd /opt/mywebsite
docker compose up -d --build
docker compose ps
curl -fsS "http://127.0.0.1:${HTTP_PORT:-8088}/api/health"
```

Expect `{"status":"ok"}` (or equivalent health JSON).

### 2.4 Acceptance (first IP access)

- Open `http://YOUR_SERVER_IP:8088` (or via domain once DNS exists)
- Home / navigation loads
- Login with production admin credentials
- Tools → 进货单识别: upload → recognize → WeChat text (needs valid OCR key + outbound access to DashScope)

Logs:

```bash
docker compose logs -f backend
docker compose logs -f nginx
docker compose logs -f mysql
```

---

## 3. Domain + HTTPS edge

Goal: browser hits `https://your.domain`, host proxy terminates TLS, forwards to Compose on `127.0.0.1:8088`.

### 3.1 DNS

Create an **A** record: `your.domain` → server public IP. Wait until it resolves:

```bash
dig +short your.domain
```

### 3.2 Option A — Caddy (recommended)

Install Caddy (Ubuntu package or official repo). Example site file — also copied as [`caddy.Caddyfile.example`](./caddy.Caddyfile.example):

```caddy
your.domain {
        encode gzip
        reverse_proxy 127.0.0.1:8088
}
```

```bash
sudo cp docs/ops/caddy.Caddyfile.example /etc/caddy/Caddyfile
# edit your.domain
sudo systemctl enable --now caddy
sudo systemctl reload caddy
curl -fsSI https://your.domain/api/health
```

Caddy obtains and renews Let’s Encrypt certificates automatically when ports 80/443 are reachable.

### 3.3 Option B — Nginx + Certbot

```nginx
server {
    listen 80;
    server_name your.domain;

    location / {
        proxy_pass http://127.0.0.1:8088;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

Then:

```bash
sudo apt-get install -y nginx certbot python3-certbot-nginx
sudo certbot --nginx -d your.domain
```

### 3.4 After HTTPS works

- Prefer closing public access to `:8088` in the cloud security group (only 80/443 + 22).
- Keep Compose on `HTTP_PORT=8088` bound for local proxy use.

---

## 4. Backup routine (Linux)

### 4.1 Manual dump

From repo root on the server:

```bash
chmod +x scripts/backup-mysql.sh scripts/deploy.sh
./scripts/backup-mysql.sh
ls -la backups/
```

### 4.2 Daily cron

```bash
crontab -e
```

Add (adjust path/user):

```cron
15 3 * * * cd /opt/mywebsite && /usr/bin/bash scripts/backup-mysql.sh >> /opt/mywebsite/backups/cron.log 2>&1
```

Optionally copy dumps off-box (object storage / another machine). `backups/` is gitignored.

### 4.3 Restore drill (once)

See [backup.md](./backup.md). On Linux:

```bash
docker compose stop backend nginx
./scripts/backup-mysql.sh   # safety dump first
gunzip -c backups/jasper_platform-YYYYMMDD-HHMMSS.sql.gz 2>/dev/null \
  | docker compose exec -T mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" jasper_platform
# if the dump is uncompressed .sql:
# docker compose exec -T mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" jasper_platform < backups/jasper_platform-YYYYMMDD-HHMMSS.sql
docker compose start backend nginx
curl -fsS http://127.0.0.1:8088/api/health
```

Load `MYSQL_ROOT_PASSWORD` from `.env` before restore. Never run `docker compose down -v` unless you intend to wipe the DB volume.

---

## 5. Ongoing feature release habit

### 5.1 Develop on the laptop

1. IDE: Vite `:5173` + Spring Boot `:8080` ([local-setup.md](./local-setup.md))
2. Accept the feature locally
3. If Docker/env touched: `docker compose up -d --build` smoke on the laptop
4. New secrets: placeholder in `.env.example` only; real values in laptop + server `.env`
5. Commit and push to the private remote

### 5.2 Publish on the VPS

```bash
ssh user@YOUR_SERVER_IP
cd /opt/mywebsite
./scripts/deploy.sh
```

Equivalent manual steps:

```bash
cd /opt/mywebsite
git pull
docker compose up -d --build
docker compose ps
curl -fsS http://127.0.0.1:8088/api/health
```

Then spot-check the pages/APIs you changed (and OCR if backend OCR code changed).

### 5.3 What to rebuild

| Change | Action |
|--------|--------|
| Frontend only | `git pull` then `docker compose up -d --build nginx` |
| Backend / OCR | Rebuild `backend` (or full `--build`) |
| New env vars | Edit server `.env`, then `up -d --build` |
| DB schema | Backup first → deploy → watch backend logs |
| Bad release | `git checkout <good-sha>` → `docker compose up -d --build`; restore DB dump if needed |

### 5.4 Why no CI/CD yet

For a personal site, SSH + `deploy.sh` is enough. Add GitHub Actions later when releases are frequent.

---

## 6. Ops risks checklist

- [ ] 2 GB RAM: avoid heavy parallel builds; watch `free -h` during `--build`
- [ ] Outbound HTTPS from VPS to `PURCHASE_OCR_BASE_URL` works (China region endpoint fits a CN VPS)
- [ ] `.env` mode `600`; admin password rotated from defaults
- [ ] MySQL not published to the public internet
- [ ] Disk: `df -h`; prune old images (`docker image prune`) and old dumps occasionally
- [ ] Purchase-order OCR session data is not in MySQL — backups cover navigation/admin content, not OCR sessions

---

## 7. Quick command card

```bash
# first boot
cd /opt/mywebsite && cp .env.example .env && nano .env
docker compose up -d --build

# daily release
./scripts/deploy.sh

# backup
./scripts/backup-mysql.sh

# logs
docker compose logs -f backend
```
