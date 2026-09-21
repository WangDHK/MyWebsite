# Backup jasper_platform from the Compose MySQL service.
# Run from repo root. Requires Docker Desktop and a populated .env.

$ErrorActionPreference = "Stop"

if (-not (Test-Path ".env")) {
    Write-Error "Missing .env — copy .env.example first."
}

Get-Content ".env" | ForEach-Object {
    if ($_ -match '^\s*#' -or $_ -match '^\s*$') { return }
    $name, $value = $_ -split "=", 2
    if ($name -and $value) {
        Set-Item -Path "Env:$($name.Trim())" -Value $value.Trim()
    }
}

if (-not $env:MYSQL_ROOT_PASSWORD) {
    Write-Error "MYSQL_ROOT_PASSWORD is not set in .env"
}

New-Item -ItemType Directory -Force backups | Out-Null
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$out = Join-Path "backups" "jasper_platform-$stamp.sql"

Write-Host "Dumping jasper_platform -> $out"
docker compose exec -T mysql mysqldump `
    -uroot `
    -p"$env:MYSQL_ROOT_PASSWORD" `
    --single-transaction `
    --routines `
    --triggers `
    jasper_platform | Set-Content -Encoding utf8 $out

Write-Host "Done. Keep this file outside git (backups/ is gitignored)."
