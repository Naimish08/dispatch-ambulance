# Simple Demo Script for Ambulance Dispatch System
# This script helps demonstrate Load Balancing, Replication, and Fault Tolerance

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Ambulance Dispatch System Demo" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Check if servers are running
Write-Host "Step 1: Testing if system is running..." -ForegroundColor Yellow
try {
    $response = Invoke-WebRequest -Uri "http://localhost:8080/health" -UseBasicParsing -TimeoutSec 3
    if ($response.StatusCode -eq 200) {
        Write-Host "✓ System is running!" -ForegroundColor Green
    }
} catch {
    Write-Host "✗ System is not running. Please start the servers first." -ForegroundColor Red
    Write-Host "  See README.md for instructions." -ForegroundColor Yellow
    exit 1
}

Write-Host ""
Write-Host "⚠ IMPORTANT: Make sure ambulance nodes are running!" -ForegroundColor Yellow
Write-Host "  If you see 'No available ambulances', run: .\start-ambulances.ps1" -ForegroundColor Yellow
Write-Host ""

Write-Host ""
Write-Host "Step 2: How to send requests (manual only)" -ForegroundColor Yellow
Write-Host "  You control when requests are sent. Two options:" -ForegroundColor Gray
Write-Host ""
Write-Host "  A) Terminal (PowerShell) example:" -ForegroundColor Cyan
Write-Host "     Copy/paste the snippet below and edit requesterId/coords as needed:" -ForegroundColor Gray
Write-Host ""
Write-Host "     Invoke-WebRequest -Uri 'http://localhost:8080/dispatch'" -ForegroundColor White
Write-Host "       -Method POST -ContentType 'application/json'" -ForegroundColor White
Write-Host '       -Body ''{"requesterId":"REQ-1","latitude":40.12,"longitude":-74.05}''' -ForegroundColor White
Write-Host "       -UseBasicParsing" -ForegroundColor White
Write-Host ""
Write-Host "  B) Postman setup:" -ForegroundColor Cyan
Write-Host "     - Method: POST" -ForegroundColor White
Write-Host "     - URL: http://localhost:8080/dispatch" -ForegroundColor White
Write-Host "     - Headers: Content-Type: application/json" -ForegroundColor White
Write-Host "     - Body (raw, JSON):" -ForegroundColor White
Write-Host '       {"requesterId":"REQ-POSTMAN","latitude":40.25,"longitude":-74.07}' -ForegroundColor White
Write-Host ""
Write-Host "  Tip: Send several requests to observe NGINX load balancing across gateways." -ForegroundColor Gray

Write-Host ""
Write-Host "Step 3: Checking Nginx Load Balancing Stats..." -ForegroundColor Yellow
try {
    $stats = Invoke-WebRequest -Uri "http://localhost:8080/nginx_status" -UseBasicParsing
    Write-Host $stats.Content -ForegroundColor Cyan
} catch {
    Write-Host "  Could not fetch nginx status" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "Step 4: Viewing Analytics..." -ForegroundColor Yellow
try {
    $analytics = Invoke-WebRequest -Uri "http://localhost:8080/analytics" -UseBasicParsing
    $json = $analytics.Content | ConvertFrom-Json
    Write-Host "  Total Dispatches: $($json.totalDispatches)" -ForegroundColor Cyan
    Write-Host "  Average ETA: $($json.avgEtaMin) minutes" -ForegroundColor Cyan
    Write-Host "  Ambulance Usage:" -ForegroundColor Cyan
    $json.usage.PSObject.Properties | ForEach-Object {
        Write-Host "    $($_.Name): $($_.Value) dispatches" -ForegroundColor Gray
    }
} catch {
    Write-Host "  Could not fetch analytics" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "Step 5: Checking Replication Logs..." -ForegroundColor Yellow
if (Test-Path "dispatch.log") {
    $replicationLogs = Get-Content "dispatch.log" | Select-String "REPLICATE" | Select-Object -Last 5
    if ($replicationLogs) {
        Write-Host "  Recent replication activity:" -ForegroundColor Cyan
        $replicationLogs | ForEach-Object {
            Write-Host "    $_" -ForegroundColor Gray
        }
    } else {
        Write-Host "  No recent replication logs found" -ForegroundColor Yellow
    }
} else {
    Write-Host "  dispatch.log not found" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Demo Complete!" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "To demonstrate Fault Tolerance:" -ForegroundColor Yellow
Write-Host "  1. Stop one RMI server (Ctrl+C in its terminal)" -ForegroundColor White
Write-Host "  2. Run this script again - requests will still work!" -ForegroundColor White
Write-Host "  3. Check dispatch.log for LB_FAIL and REPLICATE_FAIL entries" -ForegroundColor White
Write-Host ""

