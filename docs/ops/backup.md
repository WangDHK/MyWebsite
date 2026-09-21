# MySQL backup & restore (local Docker)

Goal: practice a **dump → file → restore** loop on the Compose MySQL volume. A backup you have never restored is not a backup.

## Prerequisites

- Stack running: `docker compose up -d`
- `.env` present with `MYSQL_ROOT_PASSWORD`
- Run commands from the **repo root**

## Backup (mysqldump)

PowerShell (Windows):

```powershell
.\scripts\backup-mysql.ps1
```

Or manually:

```powershell
New-Item -ItemType Directory -Force backups | Out-Null
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
docker compose exec -T mysql mysqldump -uroot -p"$env:MYSQL_ROOT_PASSWORD" --single-transaction --routines --triggers jasper_platform | Set-Content -Encoding utf8 "backups\jasper_platform-$stamp.sql"
```

Load password from `.env` if needed:

```powershell
Get-Content .env | ForEach-Object {
  if ($_ -match '^\s*MYSQL_ROOT_PASSWORD=(.*)$') { $env:MYSQL_ROOT_PASSWORD = $Matches[1].Trim() }
}
```

Git ignores `backups/` — keep dumps off remote git.

## Restore (destructive)

Restoring **replaces** data in `jasper_platform`. Prefer restoring into a throwaway volume first when practicing.

1. Stop backend so it is not writing during import (optional but safer):

```powershell
docker compose stop backend nginx
```

2. Import:

```powershell
Get-Content .\backups\jasper_platform-YYYYMMDD-HHMMSS.sql -Raw | docker compose exec -T mysql mysql -uroot -p"$env:MYSQL_ROOT_PASSWORD" jasper_platform
```

3. Start again:

```powershell
docker compose start backend nginx
```

4. Check: open the site and `curl http://127.0.0.1:8088/api/about`.

## Full “empty volume” drill (optional)

```powershell
docker compose down
# WARNING: deletes DB files in the named volume
docker volume rm mywebsite_mysql_data
docker compose up -d
# then import a dump if you want seeded-from-backup instead of JPA seed
```

Only run `volume rm` when you intentionally want a blank database.

## What this does *not* cover yet

- Off-machine copy (USB / object storage)
- Automated cron on a Linux server
- Point-in-time recovery / binlogs

Those belong to later server ops (O2+), not this local drill.
