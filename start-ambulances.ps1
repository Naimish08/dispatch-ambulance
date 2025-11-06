# Start Ambulance Nodes Script
# This script starts ambulance nodes that send heartbeats to the dispatch servers

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Starting Ambulance Nodes" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Check if compiled classes exist
if (-not (Test-Path "out\ambulance_node\AmbulanceNode.class")) {
    Write-Host "Error: Classes not compiled. Please run:" -ForegroundColor Red
    Write-Host "  javac -d out @sources.txt" -ForegroundColor Yellow
    exit 1
}

# Check if servers are running
Write-Host "Checking if dispatch servers are running..." -ForegroundColor Yellow
$serversRunning = $false
try {
    $response = Invoke-WebRequest -Uri "http://localhost:8080/health" -UseBasicParsing -TimeoutSec 2 -ErrorAction SilentlyContinue
    if ($response.StatusCode -eq 200) {
        $serversRunning = $true
        Write-Host "✓ Servers are running" -ForegroundColor Green
    }
} catch {
    Write-Host "⚠ Warning: Could not verify servers. Make sure they are running on ports 5099, 5199, 5299" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "Starting 5 ambulance nodes..." -ForegroundColor Yellow
Write-Host "  They will send heartbeats to server on port 5099" -ForegroundColor Gray
Write-Host "  (Data will replicate to other servers automatically)" -ForegroundColor Gray
Write-Host ""

# Start 5 ambulance nodes in background jobs
for ($i = 1; $i -le 5; $i++) {
    $ambId = "AMB-$i"
    $lat = 40.0 + ($i * 0.01)
    $lon = -74.0 - ($i * 0.01)
    
    $job = Start-Job -ScriptBlock {
        param($ambId, $lat, $lon)
        java -cp out ambulance_node.AmbulanceLauncher $ambId $lat $lon localhost 5099
    } -ArgumentList $ambId, $lat, $lon
    
    Write-Host "  Started $ambId at location ($lat, $lon)" -ForegroundColor Green
    Start-Sleep -Milliseconds 200
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Ambulance nodes started!" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Ambulances are now sending heartbeats to the servers." -ForegroundColor Green
Write-Host "Wait 2-3 seconds, then try sending a dispatch request." -ForegroundColor Yellow
Write-Host ""
Write-Host "To stop ambulance nodes, run:" -ForegroundColor White
Write-Host "  Stop-Job -Name Job*" -ForegroundColor Gray
Write-Host "  Remove-Job -Name Job*" -ForegroundColor Gray
Write-Host ""

