# ==============================================================================
# Pomegranate Disease Detection System — Database Guide Demonstration Script
# Compatible with PostgreSQL 18.6 & pgAdmin 4
# ==============================================================================

Write-Host "=================================================================" -ForegroundColor Green
Write-Host " Pomegranate Crop Disease Detection - Guide Database Inspector" -ForegroundColor Yellow
Write-Host "=================================================================" -ForegroundColor Green
Write-Host ""
Write-Host "Database Connection Parameters:" -ForegroundColor Cyan
Write-Host "  RDBMS:        PostgreSQL 18.6"
Write-Host "  Database:     pomegranate_db"
Write-Host "  Host:Port:    localhost:5432"
Write-Host "  Username:     postgres"
Write-Host "  Password:     postgres"
Write-Host ""

$psql = "C:\Program Files\PostgreSQL\18\bin\psql.exe"
$env:PGPASSWORD = "postgres"

if (-not (Test-Path $psql)) {
    Write-Host "[ERROR] psql.exe not found at $psql" -ForegroundColor Red
    exit 1
}

Write-Host "[1/4] Database Tables (PostgreSQL Schema):" -ForegroundColor Magenta
& $psql -U postgres -h 127.0.0.1 -d pomegranate_db -c "\dt"

Write-Host ""
Write-Host "[2/4] Seed Users & Role-Based Access Control (RBAC):" -ForegroundColor Magenta
& $psql -U postgres -h 127.0.0.1 -d pomegranate_db -c "SELECT id, username, email, role, preferred_language FROM users;"

Write-Host ""
Write-Host "[3/4] Bilingual ICAR-NRCP Advisory Knowledge Base (EN & MR):" -ForegroundColor Magenta
& $psql -U postgres -h 127.0.0.1 -d pomegranate_db -c "SELECT id, disease_key, language_code, disease_common_name, trusted_source FROM advisories ORDER BY id ASC;"

Write-Host ""
Write-Host "[4/4] Crop Diagnostic Scans & Dual-Classifier Predictions:" -ForegroundColor Magenta
& $psql -U postgres -h 127.0.0.1 -d pomegranate_db -c "SELECT s.id AS scan_id, s.organ_type, s.status, s.scanned_at, p.final_diagnosis, p.xgb_predicted_class, ROUND(p.xgb_confidence::numeric, 4) AS xgb_conf, p.ridge_predicted_class, p.classifiers_agreed FROM scans s LEFT JOIN predictions p ON s.id = p.scan_id ORDER BY s.id DESC LIMIT 5;"

Write-Host ""
Write-Host "=================================================================" -ForegroundColor Green
Write-Host "Options to present to your Guide:" -ForegroundColor Yellow
Write-Host "  [P] Launch pgAdmin 4 GUI" -ForegroundColor Cyan
Write-Host "  [I] Open Interactive psql Terminal" -ForegroundColor Cyan
Write-Host "  [Q] Exit" -ForegroundColor Cyan
Write-Host "=================================================================" -ForegroundColor Green

$choice = Read-Host "Enter your choice (P / I / Q)"

if ($choice -eq 'P' -or $choice -eq 'p') {
    $pgAdmin = "C:\Program Files\PostgreSQL\18\pgAdmin 4\runtime\pgAdmin4.exe"
    if (Test-Path $pgAdmin) {
        Write-Host "Launching pgAdmin 4 GUI..." -ForegroundColor Green
        Start-Process $pgAdmin
    } else {
        Write-Host "pgAdmin 4 not found at expected location." -ForegroundColor Red
    }
} elseif ($choice -eq 'I' -or $choice -eq 'i') {
    Write-Host "Opening interactive psql session. Type \q to exit." -ForegroundColor Green
    & $psql -U postgres -h 127.0.0.1 -d pomegranate_db
} else {
    Write-Host "Exiting. All records are safely preserved in PostgreSQL 18." -ForegroundColor Green
}
