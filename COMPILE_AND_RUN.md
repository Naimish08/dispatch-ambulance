# Complete Step-by-Step Guide to Compile and Run

## Step 1: Compile the Project

**In PowerShell, run this ONE command:**
```powershell
javac -encoding UTF-8 -d out (Get-ChildItem -Recurse -Filter *.java | ForEach-Object { $_.FullName })
```

**OR if that doesn't work, use this:**
```powershell
$files = Get-ChildItem -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d out $files
```

Wait for compilation to finish (should see no errors).

---

## Step 2: Start the 3 RMI Servers

**Open 3 separate PowerShell terminals** (keep them all open):

**Terminal 1:**
```powershell
cd "C:\Users\Naimish Shah\Desktop\ambulance-dispatch-system"
java -cp out dispatch_server.DispatchServer 0
```

**Terminal 2:**
```powershell
cd "C:\Users\Naimish Shah\Desktop\ambulance-dispatch-system"
java -cp out dispatch_server.DispatchServer 1
```

**Terminal 3:**
```powershell
cd "C:\Users\Naimish Shah\Desktop\ambulance-dispatch-system"
java -cp out dispatch_server.DispatchServer 2
```

**Wait until you see "SERVER_STARTED" in each terminal.**

---

## Step 3: Start Ambulance Nodes

**Open a NEW PowerShell terminal:**
```powershell
cd "C:\Users\Naimish Shah\Desktop\ambulance-dispatch-system"
.\start-ambulances.ps1
```

**OR start them manually (in separate terminals):**
```powershell
java -cp out ambulance_node.AmbulanceLauncher AMB-1 40.1 -74.05 localhost 5099
java -cp out ambulance_node.AmbulanceLauncher AMB-2 40.2 -74.06 localhost 5099
java -cp out ambulance_node.AmbulanceLauncher AMB-3 40.3 -74.07 localhost 5099
```

**Wait 3-5 seconds** for heartbeats to register. Check `dispatch.log` - you should see `HEARTBEAT` entries.

---

## Step 4: Start Docker (Nginx + Gateways)

**In a NEW PowerShell terminal:**
```powershell
cd "C:\Users\Naimish Shah\Desktop\ambulance-dispatch-system"
type nul > dispatch.log
docker compose up --build -d
```

Wait 10-15 seconds for containers to start.

---

## Step 5: Test the System

**Send a request using PowerShell:**
```powershell
Invoke-WebRequest -Uri 'http://localhost:8080/dispatch' -Method POST -ContentType 'application/json' -Body '{"requesterId":"REQ-1","latitude":40.1,"longitude":-74.05}' -UseBasicParsing
```

**OR use Postman:**
- Method: POST
- URL: http://localhost:8080/dispatch
- Headers: Content-Type: application/json
- Body (raw, JSON):
```json
{
  "requesterId": "REQ-1",
  "latitude": 40.1,
  "longitude": -74.05
}
```

---

## Step 6: Check Logs

**View replication logs:**
```powershell
Get-Content dispatch.log | Select-String "REPLICATE"
```

**View all recent logs:**
```powershell
Get-Content dispatch.log -Tail 20
```

---

## Troubleshooting

### "No available ambulances" error:
1. Make sure ambulance nodes are running (Step 3)
2. Wait 3-5 seconds after starting ambulances
3. Check `dispatch.log` for `HEARTBEAT` entries
4. If no heartbeats, check that server on port 5099 is running

### No REPLICATE_SEND/APPLY logs:
1. Make sure ALL 3 servers are running
2. Send a request that successfully assigns an ambulance
3. Check `dispatch.log` - replication only happens when state changes
4. Make sure servers can reach each other (all on localhost)

### Compilation errors:
- Make sure you're in the project root directory
- Make sure Java JDK 17+ is installed: `java -version`
- Try the alternative compile command above

### Docker errors:
- Make sure Docker Desktop is running
- Check: `docker compose ps` (should show 4 containers running)

---

## Quick Status Check

**Check if everything is running:**
```powershell
# Check Docker
docker compose ps

# Check if system responds
Invoke-WebRequest -Uri 'http://localhost:8080/health' -UseBasicParsing

# Check logs
Get-Content dispatch.log -Tail 10
```

---

## Stop Everything

**Stop Docker:**
```powershell
docker compose down
```

**Stop servers:** Press Ctrl+C in each terminal running a server

**Stop ambulance nodes:** Press Ctrl+C in terminals running ambulances, or:
```powershell
Stop-Job -Name Job*
Remove-Job -Name Job*
```

