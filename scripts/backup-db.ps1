<#
.SYNOPSIS
    Production Database Backup Script for PomeShield
.DESCRIPTION
    Creates a compressed, custom-format PostgreSQL backup using pg_dump.
.EXAMPLE
    .\backup-db.ps1
    .\backup-db.ps1 -OutputDir "C:\Backups" -DbName "pomegranate_db"
#>

param(
    [string]$DbName = "pomegranate_db",
    [string]$DbHost = "localhost",
    [string]$DbPort = "5432",
    [string]$DbUser = "postgres",
    [string]$OutputDir = "$PSScriptRoot\..\backups"
)

$ErrorActionPreference = "Stop"

# Auto-locate pg_dump
$pgBin = "C:\Program Files\PostgreSQL\18\bin"
if (-not (Test-Path "$pgBin\pg_dump.exe")) {
    $found = Get-Command pg_dump.exe -ErrorAction SilentlyContinue
    if ($found) { $pgBin = Split-Path $found.Source }
}

$pgDump = "$pgBin\pg_dump.exe"
if (-not (Test-Path $pgDump)) {
    Write-Error "pg_dump.exe not found at $pgDump or in PATH."
    exit 1
}

if (-not (Test-Path $OutputDir)) {
    New-Item -ItemType Directory -Path $OutputDir -Force | Out-Null
}

$timestamp = Get-Date -Format "yyyyMMdd_HHmmss"
$dumpFile = "$OutputDir\${DbName}_${timestamp}.dump"

Write-Host "=================================================" -ForegroundColor Cyan
Write-Host " PomeShield Database Backup Tool" -ForegroundColor Cyan
Write-Host " Source: ${DbHost}:${DbPort}/${DbName}" -ForegroundColor Cyan
Write-Host " Destination: $dumpFile" -ForegroundColor Cyan
Write-Host "=================================================" -ForegroundColor Cyan

& $pgDump -h $DbHost -p $DbPort -U $DbUser -d $DbName -Fc -Z 6 -f $dumpFile

if ($LASTEXITCODE -eq 0 -and (Test-Path $dumpFile)) {
    $size = (Get-Item $dumpFile).Length
    $hash = (Get-FileHash $dumpFile -Algorithm SHA256).Hash
    Write-Host "[SUCCESS] Backup completed successfully!" -ForegroundColor Green
    Write-Host " File: $dumpFile" -ForegroundColor Green
    Write-Host " Size: $size bytes ($([math]::Round($size / 1KB, 2)) KB)" -ForegroundColor Green
    Write-Host " SHA-256: $hash" -ForegroundColor Green
    return $dumpFile
} else {
    Write-Error "[FAILURE] pg_dump failed with exit code $LASTEXITCODE."
    exit 1
}
