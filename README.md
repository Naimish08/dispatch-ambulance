Distributed Ambulance Dispatch System (DADS)

Overview
- A Java 17 demo project that integrates 7 distributed-systems experiments in one runnable app: RMI RPC, multithreading, clock sync, leader election, data replication, load balancing, and MapReduce-style analytics.
- Everything runs locally on a single machine for demonstration. No external services required.

Project entry points
- demo.DemoLauncher: Starts 3 dispatch servers, 5 ambulance nodes (heartbeats), and a client that sends sample requests.
- analytics.MapReduceSimulator: Parses dispatch.log and prints simple analytics after the demo runs.

Prerequisites
- Java JDK 17 or newer (verify with: java -version)
- Any IDE (IntelliJ IDEA recommended) or PowerShell/Command Prompt on Windows

How to run (IntelliJ IDEA)
1) Open the project folder in IntelliJ.
2) Ensure Project SDK is set to Java 17+ (File > Project Structure > Project SDK).
3) Locate and run the main class demo.DemoLauncher.
   - IntelliJ will build and run it automatically.
   - You should see console logs indicating servers starting, ambulances sending heartbeats, and client assignments.
4) After the demo finishes (or while it is running), a file named dispatch.log is created in the project root.
5) To view analytics, run the main class analytics.MapReduceSimulator.
   - It reads dispatch.log and prints total dispatches, average ETA, and usage counts per ambulance.

How to run (Windows PowerShell, no IDE)
Note: Commands assume the project root is the current directory and Java 17+ is on PATH.

1) Compile sources to an output folder (out):
   - Create an out directory:
     mkdir out
   - Collect all .java files and compile:
     Get-ChildItem -Recurse -Filter *.java | ForEach-Object { $_.FullName } > sources.txt
     javac -d out @sources.txt

2) Run the demo launcher (this starts servers, ambulances, and client):
   java -cp out demo.DemoLauncher

3) After the demo completes, run analytics over the produced log:
   java -cp out analytics.MapReduceSimulator

Outputs to expect
- Console logs showing:
  - Server startup, leader election status, clock-sync messages
  - Ambulance heartbeats, state replication, client assignments, load-balancer routing
- File dispatch.log at the project root containing the same events; this is the input for the MapReduceSimulator.

Troubleshooting
- Port already in use: The demo uses RMI registry ports 5099, 5199, 5299 (see utils.Constants). Close any process using those ports or adjust the array in Constants.java.
- Access denied writing dispatch.log: Ensure you have write permissions in the project directory, or change LOG_FILE in utils.Constants.
- Class not found when running from terminal: Double-check that you compiled into out and that you use -cp out when running java.
- Wrong Java version: Ensure javac/java point to JDK 17+.

Advanced: running components manually
- Start just one server (serverId 0):
  java -cp out dispatch_server.DispatchServer 0
- Start an ambulance node (example):
  java -cp out ambulance_node.AmbulanceNode AMB-1 40.0 -74.0 localhost 5099
  (If you prefer code-based start, use DemoLauncher which does this automatically.)
- Run the client to send requests:
  java -cp out client.ClientApp

Where to change settings
- utils/Constants.java
  - RMI_SERVICE_NAME
  - RMI_REGISTRY_PORTS (default: 5099, 5199, 5299)
  - Intervals (heartbeats, clock sync)
  - LOG_FILE (default: dispatch.log)

What's left to set up?
- Mandatory
  - Install Java JDK 17+ and ensure java/javac are on PATH.
  - Ensure ports 5099, 5199, 5299 are free on your machine. If blocked by firewall, allow Java to listen on these ports (RMI registries).
  - Nothing else is required for the local demo; all components run in-process via DemoLauncher.
- Optional (only if you want to extend the demo)
  - Persistence: Not included. The demo uses in-memory replication only. The previous database stub has been removed to simplify the project.
  - Multi-machine run: Replace "localhost" with each server's hostname/IP in code or constants, open the above ports on each host, and make sure hosts can reach each other. Keep the same RMI_SERVICE_NAME across nodes.
  - Tuning: Adjust heartbeat intervals and clock sync frequency in utils/Constants.java to simulate different loads and timings.

NGINX HTTP load balancer (via HTTP Gateways)
- Overview
  - Java RMI isn’t safe to load-balance directly with TCP L4 because stubs must reach the same JVM. This repo includes a tiny HTTP Gateway per RMI node and an NGINX front that round‑robins HTTP requests.
- What was added
  - gateway/HttpGateway.java: exposes HTTP endpoints and proxies to RMI:
    - GET /health → 200 OK for health checks
    - POST /dispatch (or GET with query) with fields requesterId, latitude/lat, longitude/lon
  - Dockerfile.gateway: builds a small image containing the HTTP gateway.
  - nginx.conf: NGINX upstream with three gateways.
  - docker-compose.yml: spins up 3 gateways + one nginx.

TL;DR: Run with Docker Compose (Windows)
1) Make sure the three Dispatch servers are running on the host (outside Docker):
   - Compile (from project root, PowerShell):
     mkdir out
     Get-ChildItem -Recurse -Filter *.java | ForEach-Object { $_.FullName } > sources.txt
     javac -d out @sources.txt
   - Start each server in its own terminal:
     java -cp out dispatch_server.DispatchServer 0  # listens on 5099
     java -cp out dispatch_server.DispatchServer 1  # listens on 5199
     java -cp out dispatch_server.DispatchServer 2   # listens on 5299
2) Ensure a dispatch.log file exists in the project root (gateways read it for /analytics):
     type nul > dispatch.log
3) Build and start gateways + NGINX:
     docker compose up --build -d
4) Health check (should return OK):
     curl http://localhost:8080/health
5) Send a test dispatch request through NGINX:
   - curl (JSON):
     curl -X POST "http://localhost:8080/dispatch" -H "Content-Type: application/json" -d '{"requesterId":"REQ-1","latitude":40.1,"longitude":-74.05}'
   - PowerShell Invoke-RestMethod:
     $body = @{ requesterId = "REQ-1"; latitude = 40.1; longitude = -74.05 } | ConvertTo-Json
     Invoke-RestMethod -Method Post -Uri "http://localhost:8080/dispatch" -ContentType "application/json" -Body $body
6) View analytics (JSON):
     curl http://localhost:8080/analytics
7) Useful commands:
  - See running containers: docker compose ps
  - Tail logs: docker compose logs -f nginx-lb
  - Stop everything: docker compose down -v

Notes
- Instead of starting servers manually, you can run demo.DemoLauncher to bring up servers and ambulances in-process; however, the Docker gateways/NGINX expect the RMI servers to be reachable at host ports 5099/5199/5299.
- Make sure Docker Desktop is running on Windows and that port 8080 is free on your host.
- Prereqs on Windows (Docker Desktop)
  - Install Docker Desktop for Windows (includes Docker Compose v2). Ensure Docker Desktop is running and WSL integration is optional.
- How to run the system with NGINX in front (Windows)
  1) Start the three DispatchServer RMI nodes on the host (outside Docker):
     - Compile (Windows PowerShell):
       mkdir out
       Get-ChildItem -Recurse -Filter *.java | ForEach-Object { $_.FullName } > sources.txt
       javac -d out @sources.txt
     - Start each server in its own terminal (or use DemoLauncher if you prefer):
       java -cp out dispatch_server.DispatchServer 0  # listens on 5099
       java -cp out dispatch_server.DispatchServer 1  # listens on 5199
       java -cp out dispatch_server.DispatchServer 2  # listens on 5299
  2) Build and start gateways + NGINX with Docker Compose from the project root:
       docker compose up --build -d
     - This builds the gateway image from Dockerfile.gateway and starts:
       - gateway1→RMI 5099, gateway2→RMI 5199, gateway3→RMI 5299
       - nginx listening on host port 8080
  3) Test through NGINX:
       curl -X POST "http://localhost:8080/dispatch" \
         -H "Content-Type: application/json" \
         -d '{"requesterId":"REQ-1","latitude":40.1,"longitude":-74.05}'
     - PowerShell alternative (Invoke-RestMethod):
       $body = @{ requesterId = "REQ-1"; latitude = 40.1; longitude = -74.05 } | ConvertTo-Json
       Invoke-RestMethod -Method Post -Uri "http://localhost:8080/dispatch" -ContentType "application/json" -Body $body
     - You should receive a plain-text assignment message.
  4) Health check:
       curl http://localhost:8080/health
  5) Analytics over HTTP (JSON):
       curl http://localhost:8080/analytics
     - Example response:
       {"totalDispatches":10,"avgEtaMin":"2.30","usage":{"AMB-1":4,"AMB-3":6}}
     - Note: The gateways read analytics from dispatch.log. Ensure the file exists in the project root before starting Docker Compose (create an empty file if needed):
       type nul > dispatch.log

- Environment/config knobs
  - Gateways env vars (set in docker-compose.yml):
    - HTTP_PORT: default 8081 inside containers
    - RMI_HOST: by default host.docker.internal (mapped to host-gateway); change if RMI servers run elsewhere
    - RMI_PORT: 5099/5199/5299 per gateway
  - NGINX: listens on 8080; edit nginx.conf to change upstreams or timeouts.

- Notes
  - If you prefer to run Dispatch servers inside Compose, you’ll need to export/bind RMI properly and use service names instead of host.docker.internal. The current setup assumes servers run on the host, matching the existing demo.
  - ClientApp and dispatch_server.LoadBalancer remain usable, but when using NGINX you can simply send HTTP requests to http://localhost:8080/dispatch instead of running ClientApp.

Explanation & flow (what happens when you run DemoLauncher)
1) Servers start
   - Class: dispatch_server.DispatchServer (3 instances on ports 5099, 5199, 5299)
   - Creates an RMI registry per port and binds DispatchService.
   - Logs: "SERVER_STARTED | id=... | port=..."
2) Leader election (Experiment: Leader Election)
   - Class: dispatch_server.LeaderElection
   - Algorithm: Simple bully — the server with the highest port becomes leader.
   - Logs: "LEADER_ELECTED | leaderPort=..." and periodic "LEADER_HEARTBEAT" from the leader.
3) Clock synchronization (Experiment: Clock Sync)
   - Class: dispatch_server.ClockSync
   - Method: Query peers, compute average offset (Cristian-like), only logs the offset.
   - Logs: "CLOCK_SYNC | myPort=... | avgOffsetMs=... | samples=..."
4) Ambulance heartbeats (Experiment: Multithreading + RPC)
   - Class: ambulance_node.AmbulanceNode (5 threads)
   - Every ~1.5s sends Heartbeat via RMI to server 5099.
   - Logs on server: "HEARTBEAT | Heartbeat{...}"
5) Replication (Experiment: Data Consistency & Replication)
   - Class: dispatch_server.ReplicationManager
   - On each heartbeat/state change, server pushes a snapshot with a monotonically increasing version to peers.
   - Logs: "REPLICATE_SEND ..." on sender, "REPLICATE_APPLY ..." on receiver (only if version is newer).
6) Load balancing (Experiment: Load Balancing)
   - Class: dispatch_server.LoadBalancer
   - Strategy: Round-robin over available servers; skips unreachable ones.
   - Logs: "LOAD_BALANCER | port=... | req=... | res=..." and "LB_FAIL" if a node is down.
7) Client requests (Experiment: RPC + Multithreading)
   - Class: client.ClientApp
   - Sends 10 concurrent requests; each request is handled by a server thread.
   - The server chooses the nearest available ambulance and marks it busy, triggers replication, and computes ETA.
   - Logs: "ASSIGNED | req=... | amb=... | etaMin=... | distKm=..." or "ASSIGNMENT_FAIL" if none available.
8) Analytics (Experiment: MapReduce-style analytics)
   - Class: analytics.MapReduceSimulator
   - Reads dispatch.log and computes total dispatches, average ETA, and usage per ambulance.
   - Output: "ANALYTICS | totalDispatches=... | avgEtaMin=..." and per-ambulance "USAGE ..." lines.

How to verify it worked
- Check dispatch.log for the sequence:
  1) SERVER_STARTED lines for all three ports.
  2) One LEADER_ELECTED line pointing to the highest port.
  3) Periodic CLOCK_SYNC and LEADER_HEARTBEAT lines.
  4) HEARTBEAT lines for AMB-1..AMB-5.
  5) ASSIGNED lines after running the client; distances and ETAs populated.
  6) REPLICATE_SEND and REPLICATE_APPLY lines showing state replication among ports 5099/5199/5299.
- Run analytics.MapReduceSimulator and confirm it prints totals and averages without errors.

No-IDE quick verification checklist (Windows PowerShell)
- javac -version shows 17+
- Compile and run as shown earlier; ensure no "port already in use" or "class not found" errors.
- If ports are busy, change Constants.RMI_REGISTRY_PORTS and re-run.

License
- Educational/demo use. No warranty.


