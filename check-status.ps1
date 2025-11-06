# Quick Status Check Script
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "System Status Check" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Check Docker
Write-Host "Docker Containers:" -ForegroundColor Yellow
docker compose ps
Write-Host ""

# Check HTTP endpoint
Write-Host "HTTP Health Check:" -ForegroundColor Yellow
try {
    $response = Invoke-WebRequest -Uri "http://localhost:8080/health" -UseBasicParsing -TimeoutSec 2
    Write-Host "✓ System is responding (Status: $($response.StatusCode))" -ForegroundColor Green
} catch {
    Write-Host "✗ System is not responding" -ForegroundColor Red
}
Write-Host ""

# Check logs
Write-Host "Recent Logs (last 10 lines):" -ForegroundColor Yellow
if (Test-Path "dispatch.log") {
    Get-Content dispatch.log -Tail 10
} else {
    Write-Host "dispatch.log not found" -ForegroundColor Yellow
}
Write-Host ""

# Check for heartbeats
Write-Host "Ambulance Heartbeats:" -ForegroundColor Yellow
if (Test-Path "dispatch.log") {
    $heartbeats = Get-Content dispatch.log | Select-String "HEARTBEAT" | Measure-Object
    Write-Host "  Found $($heartbeats.Count) heartbeat entries" -ForegroundColor Cyan
    if ($heartbeats.Count -eq 0) {
        Write-Host "  ⚠ No heartbeats found! Start ambulance nodes: .\start-ambulances.ps1" -ForegroundColor Yellow
    }
} else {
    Write-Host "  dispatch.log not found" -ForegroundColor Yellow
}
Write-Host ""

# Check for replication
Write-Host "Replication Activity:" -ForegroundColor Yellow
if (Test-Path "dispatch.log") {
    $replicate = Get-Content dispatch.log | Select-String "REPLICATE" | Measure-Object
    Write-Host "  Found $($replicate.Count) replication entries" -ForegroundColor Cyan
    if ($replicate.Count -eq 0) {
        Write-Host "  ⚠ No replication logs. Make sure:" -ForegroundColor Yellow
        Write-Host "    1. All 3 servers are running" -ForegroundColor Gray
        Write-Host "    2. Ambulances are running and sending heartbeats" -ForegroundColor Gray
        Write-Host "    3. You've sent at least one successful dispatch request" -ForegroundColor Gray
    } else {
        Write-Host "  Recent replication:" -ForegroundColor Cyan
        Get-Content dispatch.log | Select-String "REPLICATE" | Select-Object -Last 3
    }
} else {
    Write-Host "  dispatch.log not found" -ForegroundColor Yellow
}

