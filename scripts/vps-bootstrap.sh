#!/usr/bin/env bash
# First-boot bootstrap for Ubuntu 22.04 VPS (run as webuser; will prompt for sudo).
# Usage: bash ~/vps-bootstrap.sh

set -euo pipefail

DOMAIN="${DOMAIN:-www.jasperwang.xyz}"
APP_DIR="${APP_DIR:-/opt/mywebsite}"
BUNDLE="${BUNDLE:-$HOME/mywebsite.bundle}"
HTTP_PORT="${HTTP_PORT:-8088}"

echo "==> 1) Swap (2G)"
if ! swapon --show | grep -q .; then
  sudo fallocate -l 2G /swapfile
  sudo chmod 600 /swapfile
  sudo mkswap /swapfile
  sudo swapon /swapfile
  grep -q '/swapfile' /etc/fstab || echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
fi
free -h

echo "==> 2) Docker Engine + Compose plugin"
if ! command -v docker >/dev/null 2>&1; then
  sudo apt-get update
  sudo apt-get install -y ca-certificates curl git
  sudo install -m 0755 -d /etc/apt/keyrings
  curl -fsSL https://download.docker.com/linux/ubuntu/gpg | sudo gpg --dearmor -o /etc/apt/keyrings/docker.gpg
  sudo chmod a+r /etc/apt/keyrings/docker.gpg
  echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "$VERSION_CODENAME") stable" | sudo tee /etc/apt/sources.list.d/docker.list >/dev/null
  sudo apt-get update
  sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-compose-plugin
fi
sudo usermod -aG docker "$USER" || true
docker --version || sudo docker --version
sudo docker compose version

echo "==> 3) App directory from git bundle"
sudo mkdir -p "$APP_DIR"
sudo chown "$USER:$USER" "$APP_DIR"
if [[ ! -d "$APP_DIR/.git" ]]; then
  if [[ ! -f "$BUNDLE" ]]; then
    echo "Missing bundle: $BUNDLE" >&2
    exit 1
  fi
  git clone "$BUNDLE" "$APP_DIR"
fi
cd "$APP_DIR"
git log -1 --oneline

echo "==> 4) Production .env"
if [[ ! -f .env ]]; then
  cp .env.example .env
  MYSQL_PW="$(openssl rand -base64 24 | tr -d '/+=' | head -c 32)"
  JWT_SEC="$(openssl rand -base64 48 | tr -d '/+=' | head -c 48)"
  ADMIN_PW="$(openssl rand -base64 18 | tr -d '/+=' | head -c 20)"
  sed -i "s/^MYSQL_ROOT_PASSWORD=.*/MYSQL_ROOT_PASSWORD=${MYSQL_PW}/" .env
  sed -i "s/^JWT_SECRET=.*/JWT_SECRET=${JWT_SEC}/" .env
  sed -i "s/^ADMIN_PASSWORD=.*/ADMIN_PASSWORD=${ADMIN_PW}/" .env
  sed -i "s/^HTTP_PORT=.*/HTTP_PORT=${HTTP_PORT}/" .env
  chmod 600 .env
  echo
  echo "Wrote $APP_DIR/.env (chmod 600)."
  echo "ADMIN_USERNAME=admin"
  echo "ADMIN_PASSWORD=${ADMIN_PW}"
  echo "Save this admin password now. Add PURCHASE_OCR_API_KEY with: nano $APP_DIR/.env"
  echo
else
  echo ".env already exists — leaving it unchanged"
fi

echo "==> 5) Build & start Compose (uses sudo docker if group not active yet)"
if docker info >/dev/null 2>&1; then
  DOCKER=(docker)
else
  DOCKER=(sudo docker)
fi
"${DOCKER[@]}" compose up -d --build
"${DOCKER[@]}" compose ps
curl -fsS "http://127.0.0.1:${HTTP_PORT}/api/health" || true
echo

echo "==> 6) Caddy HTTPS for ${DOMAIN}"
if ! command -v caddy >/dev/null 2>&1; then
  sudo apt-get install -y debian-keyring debian-archive-keyring apt-transport-https
  curl -1sLf 'https://dl.cloudsmith.io/public/caddy/stable/gpg.key' | sudo gpg --dearmor -o /usr/share/keyrings/caddy-stable-archive-keyring.gpg
  curl -1sLf 'https://dl.cloudsmith.io/public/caddy/stable/debian.deb.txt' | sudo tee /etc/apt/sources.list.d/caddy-stable.list
  sudo apt-get update
  sudo apt-get install -y caddy
fi
sudo tee /etc/caddy/Caddyfile >/dev/null <<EOF
${DOMAIN} {
	encode gzip
	reverse_proxy 127.0.0.1:${HTTP_PORT}
}
EOF
sudo systemctl enable --now caddy
sudo systemctl reload caddy || sudo systemctl restart caddy
echo "Caddy configured for https://${DOMAIN}"
echo "Ensure DNS A record points here, and security group allows 80/443."

echo
echo "Done. Next:"
echo "  1) nano $APP_DIR/.env   # set PURCHASE_OCR_API_KEY"
echo "  2) cd $APP_DIR && ${DOCKER[*]} compose up -d"
echo "  3) curl -fsS https://${DOMAIN}/api/health"
echo "  4) Open https://${DOMAIN}"
