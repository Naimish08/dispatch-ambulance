# Demo Guide - How to Demonstrate Each Feature

## Architecture Overview

```
Client Request
    ↓
Nginx Load Balancer (port 8080)
    ↓ (distributes across)
Gateway1 → RMI Server 1 (port 5099)
Gateway2 → RMI Server 2 (port 5199)  
Gateway3 → RMI Server 3 (port 5299)
    ↓ (replicate state)
All servers replicate data to each other
```

## 1. Demonstrating Load Balancing via Nginx

### What to Show:
- Nginx distributes incoming requests across the 3 gateways

### How to Demonstrate:

1. **Start all services** (3 RMI servers + Docker containers)

2. **Start ambulance nodes** (REQUIRED - otherwise you'll get "No available ambulances"):
```powershell
.\start-ambulances.ps1
```
Wait 2-3 seconds for heartbeats to register.

3. **Send requests manually** and watch nginx distribute them:
```powershell
# PowerShell example request (copy/paste, then edit fields as needed)
Invoke-WebRequest -Uri 'http://localhost:8080/dispatch' `
  -Method POST -ContentType 'application/json' `
  -Body '{"requesterId":"REQ-1","latitude":40.12,"longitude":-74.05}' `
  -UseBasicParsing
```

Postman setup:
- Method: POST
- URL: http://localhost:8080/dispatch
- Headers: Content-Type: application/json
- Body (raw, JSON): `{ "requesterId": "REQ-POSTMAN", "latitude": 40.25, "longitude": -74.07 }`

4. **Check nginx status** to see distribution:
```powershell
curl http://localhost:8080/nginx_status
```

5. **View gateway logs** to see which gateway handled each request:
```powershell
docker compose logs gateway1 | Select-String "dispatch"
docker compose logs gateway2 | Select-String "dispatch"
docker compose logs gateway3 | Select-String "dispatch"
```

**Expected Result**: Requests are distributed across all 3 gateways

---

## 2. Demonstrating Data Replication

### What to Show:
- When one server updates its state, it replicates to all other servers
- All servers maintain consistent data

### How to Demonstrate:

1. **Send a dispatch request** (PowerShell example):
```powershell
Invoke-WebRequest -Uri 'http://localhost:8080/dispatch' `
  -Method POST -ContentType 'application/json' `
  -Body '{"requesterId":"REQ-TEST","latitude":40.1,"longitude":-74.05}' `
  -UseBasicParsing
```

2. **Check the log file** for replication entries:
```powershell
Get-Content dispatch.log | Select-String "REPLICATE"
```

**Expected Result**: You'll see entries like:
- `REPLICATE_SEND | toPort=5199 | version=X | entries=Y` - Server sending data
- `REPLICATE_APPLY | myPort=5199 | version=X | entries=Y` - Server receiving data
- `REPLICATE_SEND | toPort=5299 | version=X | entries=Y` - Server sending to another peer
- `REPLICATE_APPLY | myPort=5299 | version=X | entries=Y` - Another server receiving

3. **Send another request** and watch replication happen again:
```powershell
Invoke-WebRequest -Uri 'http://localhost:8080/dispatch' `
  -Method POST -ContentType 'application/json' `
  -Body '{"requesterId":"REQ-TEST2","latitude":40.2,"longitude":-74.06}' `
  -UseBasicParsing
Get-Content dispatch.log -Tail 10
```

**Expected Result**: Each state change triggers replication to all peers

---

## 3. Demonstrating Fault Tolerance

### What to Show:
- System continues operating when one server fails
- Nginx automatically routes to healthy gateways
- Replication attempts continue but fail gracefully for the down server

### How to Demonstrate:

1. **Start with all servers running** and send a test request:
```powershell
Invoke-WebRequest -Uri 'http://localhost:8080/dispatch' `
  -Method POST -ContentType 'application/json' `
  -Body '{"requesterId":"REQ-BEFORE","latitude":40.1,"longitude":-74.05}' `
  -UseBasicParsing
```

2. **Stop one RMI server** (e.g., press Ctrl+C in the terminal running server on port 5199)

3. **Continue sending requests** - system should still work:
```powershell
Invoke-WebRequest -Uri 'http://localhost:8080/dispatch' `
  -Method POST -ContentType 'application/json' `
  -Body '{"requesterId":"REQ-AFTER-1","latitude":40.2,"longitude":-74.06}' `
  -UseBasicParsing

Invoke-WebRequest -Uri 'http://localhost:8080/dispatch' `
  -Method POST -ContentType 'application/json' `
  -Body '{"requesterId":"REQ-AFTER-2","latitude":40.3,"longitude":-74.07}' `
  -UseBasicParsing
```

**Expected Result**: Requests still succeed! Nginx routes to healthy gateways.

4. **Check logs** to see fault tolerance in action:
```powershell
Get-Content dispatch.log -Tail 30 | Select-String -Pattern "LB_FAIL|REPLICATE_FAIL|ASSIGNED"
```

**Expected Result**: You'll see:
- `LB_FAIL | port=5199` - Gateway2 tried to connect to down server, failed
- `REPLICATE_FAIL | toPort=5199` - Replication attempts to down server fail
- `ASSIGNED | req=REQ-AFTER-1` - But requests still succeed via other gateways!

5. **Check nginx logs** to see it routing around the failed gateway:
```powershell
docker compose logs nginx-lb | Select-String "502|gateway2"
```

6. **Restart the server** to see it rejoin:
```powershell
# In a terminal, restart the server
java -cp out dispatch_server.DispatchServer 1
```

7. **Send another request** and watch replication resume:
```powershell
Invoke-WebRequest -Uri 'http://localhost:8080/dispatch' `
  -Method POST -ContentType 'application/json' `
  -Body '{"requesterId":"REQ-RECOVERED","latitude":40.4,"longitude":-74.08}' `
  -UseBasicParsing
Get-Content dispatch.log -Tail 10
```

**Expected Result**: Server rejoins and replication resumes successfully

---

## Quick Demo Script

Run the automated demo:
```powershell
.\demo.ps1
```

This script will:
- Test system health
- Send multiple requests (demonstrating load balancing)
- Show nginx stats
- Display analytics
- Show recent replication logs

---

## Troubleshooting

**Problem**: Requests fail after stopping a server
- **Solution**: Make sure you have at least 2 RMI servers running. Nginx needs at least one healthy gateway.

**Problem**: No replication logs
- **Solution**: Send a dispatch request first to trigger state changes that need replication.

**Problem**: Can't see load balancing
- **Solution**: Send multiple requests quickly. Nginx uses "least connections" algorithm, so you may need several concurrent requests to see distribution.

**Problem**: Gateway returns 502
- **Solution**: Check that the corresponding RMI server is running on the expected port (5099, 5199, or 5299).

**Problem**: Getting "No available ambulances" or "ASSIGNMENT_FAIL"
- **Solution**: You must start ambulance nodes! Run `.\start-ambulances.ps1` or start them manually. Wait 2-3 seconds after starting before sending requests.

