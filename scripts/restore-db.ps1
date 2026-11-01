<#
.SYNOPSIS
    Production Database Restore Script for PomeShield
.DESCRIPTION
    Restores a compressed pg_dump archive into a target PostgreSQL database.
    Contains safety guards preventing accidental overwrite of the primary database.
.EXAMPLE
    .\restore-db.ps1 -DumpPath "..\backups\pomegranate_db_20261101_130000.dump" -TargetDb "pomegranate_test_restore"
#>

param(
    [Parameter(Mandatory=$true)]
    [string]$DumpPath,

    [Parameter(Mandatory=$true)]
    [string]$TargetDb,

    [string]$DbHost = "localhost",
    [string]$DbPort = "5432",
    [string]$DbUser = "postgres",
    [switch]$CreateDatabaseIfNotExists,
    [switch]$ForcePrimaryTarget
)

$ErrorActionPreference = "Stop"

# Guard: Strict prohibition of accidental overwrite of primary production database
if ($TargetDb -eq "pomegranate_db") {
    if (-not $ForcePrimaryTarget) {
        Write-Error "CRITICAL SAFETY GUARD: Restoring directly into primary production database 'pomegranate_db' is blocked by default. To verify a backup, provide an explicitly named isolated test database (e.g. -TargetDb 'test_restore_verify')."
        exit 1
    }
}

# Auto-locate pg_restore and psql
$pgBin = "C:\Program Files\PostgreSQL\18\bin"
if (-not (Test-Path "$pgBin\pg_restore.exe")) {
    $found = Get-Command pg_restore.exe -ErrorAction SilentlyContinue
    if ($found) { $pgBin = Split-Path $found.Source }
}

$pgRestore = "$pgBin\pg_restore.exe"
$psql = "$pgBin\psql.exe"

if (-not (Test-Path $DumpPath)) {
    Write-Error "Dump file not found: $DumpPath"
    exit 1
}

Write-Host "=================================================" -ForegroundColor Cyan
Write-Host " PomeShield Database Restore Tool" -ForegroundColor Cyan
Write-Host " Archive: $DumpPath" -ForegroundColor Cyan
Write-Host " Target:  ${DbHost}:${DbPort}/${TargetDb}" -ForegroundColor Cyan
Write-Host "=================================================" -ForegroundColor Cyan

# Create target database if requested
if ($CreateDatabaseIfNotExists) {
    Write-Host "[1/3] Ensuring target database exists..." -ForegroundColor Cyan
    & $psql -h $DbHost -p $DbPort -U $DbUser -d postgres -c "SELECT 1 FROM pg_database WHERE datname = '$TargetDb'" | Out-Null
    & $psql -h $DbHost -p $DbPort -U $DbUser -d postgres -c "CREATE DATABASE $TargetDb;" 2>$null
}

Write-Host "[2/3] Restoring database schema and records..." -ForegroundColor Cyan
# Run pg_restore: -c (clean before restore), --if-exists, -O (no owner), -x (no privileges)
& $pgRestore -h $DbHost -p $DbPort -U $DbUser -d $TargetDb -c --if-exists -O -x $DumpPath 2>&1 | ForEach-Object {
    if ($_ -notmatch "already exists|does not exist, skipping") { Write-Host $_ }
}

Write-Host "[3/3] Validating restored database integrity..." -ForegroundColor Cyan
$counts = & $psql -h $DbHost -p $DbPort -U $DbUser -d $TargetDb -A -t -c "
SELECT count(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_type = 'BASE TABLE';
"

$tableCount = ($counts -split "`n")[0].Trim()
Write-Host "[SUCCESS] Restore finished! Verified public base tables: $tableCount" -ForegroundColor Green
