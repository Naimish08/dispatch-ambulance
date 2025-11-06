# Distributed Ambulance Dispatch System (DADS)

A simple distributed system demonstrating **Load Balancing**, **Data Replication**, and **Fault Tolerance**.

## Features Demonstrated

1. **Load Balancing via Nginx**: Requests are distributed across 3 gateway instances
2. **Data Replication**: All 3 RMI servers replicate ambulance state to each other
3. **Fault Tolerance**: System continues operating when a server fails

## Prerequisites

- Java JDK 17+ (`java -version`)
- Docker Desktop (with Docker Compose v2)

## Quick Start (Windows PowerShell)

### Step 1: Compile the project

**Easy way (use the script):**
```powershell
.\compile.ps1
```

**Manual way:**
```powershell
mkdir out
$files = Get-ChildItem -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d out $files
```

### Step 2: Start three RMI servers (run in separate terminals)
```powershell
# Terminal 1
java -cp out dispatch_server.DispatchServer 0  # Server on port 5099

# Terminal 2
java -cp out dispatch_server.DispatchServer 1  # Server on port 5199

# Terminal 3
java -cp out dispatch_server.DispatchServer 2  # Server on port 5299
```

### Step 3: Start Ambulance Nodes (IMPORTANT!)
**You need ambulance nodes running, otherwise you'll get "No available ambulances"**

**Use the script:**
```powershell
.\start-ambulances.ps1
```

**OR start manually** (in separate terminals):
```powershell
java -cp out ambulance_node.AmbulanceLauncher AMB-1 40.1 -74.05 localhost 5099
java -cp out ambulance_node.AmbulanceLauncher AMB-2 40.2 -74.06 localhost 5099
java -cp out ambulance_node.AmbulanceLauncher AMB-3 40.3 -74.07 localhost 5099
```

**Wait 3-5 seconds** for heartbeats to register. Check `dispatch.log` - you should see `HEARTBEAT` entries.

### Step 4: Create log file and start Nginx + Gateways
```powershell
type nul > dispatch.log
docker compose up --build -d
```

Wait 10-15 seconds for containers to start.

### Step 5: Test the system

**Check status first:**
```powershell
.\check-status.ps1
```

**Send a request (PowerShell):**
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

**View logs:**
```powershell
Get-Content dispatch.log -Tail 20
Get-Content dispatch.log | Select-String "REPLICATE"
```

## Demonstrating Fault Tolerance

### To show fault tolerance by bringing down a server:

1. **Stop one RMI server** (e.g., press Ctrl+C in Terminal 2 for server on port 5199)

2. **Continue sending requests** - the system will continue working:
```powershell
curl -X POST "http://localhost:8080/dispatch" -H "Content-Type: application/json" -d '{"requesterId":"REQ-4","latitude":40.4,"longitude":-74.08}'
```

3. **Check logs** to see fault tolerance in action:
```powershell
Get-Content dispatch.log -Tail 20
```

You'll see:
- `LB_FAIL` entries when the gateway tries the down server
- `REPLICATE_FAIL` entries showing replication attempts to the down server
- Requests still succeed because nginx routes to healthy gateways

4. **Restart the server** to see it rejoin:
```powershell
java -cp out dispatch_server.DispatchServer 1
```

## Demonstrating Data Replication

1. **Check dispatch.log** - you'll see `REPLICATE_SEND` and `REPLICATE_APPLY` entries showing data being replicated between servers

2. **Send a request** and check logs - all servers receive the state update:
```powershell
curl -X POST "http://localhost:8080/dispatch" -H "Content-Type: application/json" -d '{"requesterId":"REQ-5","latitude":40.5,"longitude":-74.09}'
Get-Content dispatch.log -Tail 10
```

## Useful Commands

- **View running services**: `docker compose ps`
- **View nginx logs**: `docker compose logs -f nginx-lb`
- **View gateway logs**: `docker compose logs -f gateway1` (or gateway2, gateway3)
- **Stop everything**: `docker compose down -v`
- **View system logs**: `Get-Content dispatch.log`

## Architecture

- **3 RMI Servers** (ports 5099, 5199, 5299): Handle ambulance dispatch logic, replicate state
- **3 HTTP Gateways** (gateway1, gateway2, gateway3): Convert HTTP to RMI calls
- **1 Nginx Load Balancer** (port 8080): Distributes requests across gateways
- **Ambulance Nodes**: Send heartbeats to servers (must be running for dispatches to work)

## Troubleshooting

**Problem**: Getting "No available ambulances" error
- **Solution**: 
  1. Make sure ambulance nodes are running: `.\start-ambulances.ps1`
  2. Wait 3-5 seconds after starting ambulances
  3. Check `dispatch.log` for `HEARTBEAT` entries
  4. If no heartbeats, make sure server on port 5099 is running

**Problem**: No REPLICATE_SEND/APPLY logs showing
- **Solution**:
  1. Make sure ALL 3 servers are running
  2. Replication only happens when state changes (heartbeat received or ambulance assigned)
  3. If you get "No available ambulances", no replication happens (no state change)
  4. After a successful dispatch, you should see REPLICATE_SEND and REPLICATE_APPLY in logs
  5. Check: `Get-Content dispatch.log | Select-String "REPLICATE"`

**Quick status check:**
```powershell
.\check-status.ps1
```

