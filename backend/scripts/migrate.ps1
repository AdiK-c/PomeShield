<#
.SYNOPSIS
    Explicit Database Migration Script for PomeShield Backend
.DESCRIPTION
    Decoupled migration runner. By default, inspects pending migrations (flyway:info).
    Pass -Apply to deliberately execute pending migrations.
.EXAMPLE
    .\migrate.ps1           # Runs flyway:info (dry-run/status check)
    .\migrate.ps1 -Validate # Runs flyway:validate
    .\migrate.ps1 -Apply    # Deliberately applies pending migrations
#>

param(
    [switch]$Apply,
    [switch]$Validate,
    [string]$DbName = "pomegranate_db",
    [string]$DbHost = "localhost",
    [string]$DbPort = "5432"
)

$backendDir = Split-Path -Parent $PSScriptRoot

Write-Host "=================================================" -ForegroundColor Cyan
Write-Host " PomeShield Explicit Migration Runner" -ForegroundColor Cyan
Write-Host " Database: ${DbHost}:${DbPort}/${DbName}" -ForegroundColor Cyan
Write-Host "=================================================" -ForegroundColor Cyan

if ($Apply) {
    Write-Host "[MIGRATE] Deliberately applying pending migrations..." -ForegroundColor Yellow
    mvn -f "$backendDir/pom.xml" flyway:migrate "-Ddb.name=$DbName" "-Ddb.host=$DbHost" "-Ddb.port=$DbPort"
} elseif ($Validate) {
    Write-Host "[VALIDATE] Validating migration checksums..." -ForegroundColor Cyan
    mvn -f "$backendDir/pom.xml" flyway:validate "-Ddb.name=$DbName" "-Ddb.host=$DbHost" "-Ddb.port=$DbPort"
} else {
    Write-Host "[STATUS] Inspecting database migration status (read-only)..." -ForegroundColor Green
    mvn -f "$backendDir/pom.xml" flyway:info "-Ddb.name=$DbName" "-Ddb.host=$DbHost" "-Ddb.port=$DbPort"
    Write-Host ""
    Write-Host "To deliberately execute pending migrations, run: .\migrate.ps1 -Apply" -ForegroundColor Yellow
}
