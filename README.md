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


AWS deployment and MapReduce setup

This project runs fully locally by default. If you want to try it on AWS or run analytics on larger logs, follow the options below.

AWS: simplest way (single EC2 instance)
- When to use: You want a cloud VM to demo everything on one machine (no cross-host networking headaches).
- Steps (Amazon Linux 2 or Ubuntu):
  1) Create an EC2 instance (t3.small or better) with a security group allowing inbound TCP on 5099, 5199, 5299 and SSH 22 from your IP.
  2) Install Java 17:
     - Amazon Linux 2: sudo yum install -y java-17-amazon-corretto-headless
     - Ubuntu: sudo apt-get update && sudo apt-get install -y openjdk-17-jdk
     - Verify: java -version
  3) Copy the project to the instance (choose one):
     - git clone <your-repo-url>
     - or scp the folder from your machine (Windows PowerShell):
       scp -r . ec2-user@YOUR_EC2_PUBLIC_DNS:~/ambulance-dispatch-system
  4) Compile and run on EC2 (same as local):
     cd ~/ambulance-dispatch-system
     mkdir -p out
     find src -name "*.java" > sources.txt   # On Ubuntu/AL2; on Windows use the PowerShell command from above
     javac -d out @sources.txt
     java -cp out demo.DemoLauncher
  5) Observe console output and the generated dispatch.log. You can then run:
     java -cp out analytics.MapReduceSimulator

Notes about RMI on AWS
- In this single-VM setup you don’t need to change any code. All services use localhost within the instance.
- If you later split components across multiple instances, you must:
  - Open the registry ports (defaults: 5099, 5199, 5299) between instances in security groups.
  - Also allow ephemeral TCP ports for Java RMI’s exported remote objects (or change the code to use fixed export ports). The simplest path is to keep all servers on one instance.
  - Replace hardcoded "localhost" lookups in code with the appropriate hostnames/IPs for peers:
    - dispatch_server/ReplicationManager.java (Naming.lookup)
    - dispatch_server/ClockSync.java (Naming.lookup)
    - dispatch_server/LeaderElection.java (Naming.lookup)
    - demo/DemoLauncher.java (AmbulanceNode created with "localhost")
    - client/ClientApp.java and dispatch_server/LoadBalancer.java (host parameter can be a public or private DNS name)
  - For production-style multi-host RMI, consider exporting on fixed ports and opening just those ports in the SG.

Optional: Basic CloudWatch logging
- Quickest option: stream stdout/stderr by running the app under the CloudWatch Agent or simply redirect to a file and use the CloudWatch Agent to ship the file.
- Example (redirect):
  nohup java -cp out demo.DemoLauncher > app.out 2>&1 &
  Then configure the CloudWatch Agent to ship app.out and dispatch.log.

MapReduce setup options
- You have three ways to do analytics, from simplest to most scalable:

A) Built-in simulator (no extra setup)
- Already included: analytics.MapReduceSimulator reads dispatch.log and computes totals and averages.
- Run locally or on EC2:
  java -cp out analytics.MapReduceSimulator

B) Hadoop (local/pseudo-distributed) for learning
- When to use: You want to try a real Hadoop job on one machine.
- Quick start (Ubuntu/EC2; simplified):
  1) Install Hadoop (one of many guides):
     sudo apt-get update && sudo apt-get install -y openjdk-17-jdk
     # Download a Hadoop binary release (e.g., 3.x) and extract; set HADOOP_HOME and PATH
  2) Put the log into HDFS:
     hdfs dfs -mkdir -p /data
     hdfs dfs -put dispatch.log /data/
  3) Run a simple Hadoop Streaming job to count ASSIGNED lines and average ETA using awk:
     hadoop jar $HADOOP_HOME/share/hadoop/tools/lib/hadoop-streaming-*.jar \
       -D mapreduce.job.name="dads-assignments" \
       -input /data/dispatch.log \
       -output /out/dads-assignments \
       -mapper 'awk -F"|" \'/ASSIGNED/{eta=0; for(i=1;i<=NF;i++){gsub(/^ +| +$/,"",$i); if($i ~ /^etaMin=/){split($i,a,"="); eta=a[2]}}; print "assigned\t" (eta==0?"0":eta)}\'' \
       -reducer 'awk \'BEGIN{sum=0;cnt=0} {if(NF==2){sum+=int($2);cnt++}} END{avg=(cnt>0?sum/cnt:0); print "total",cnt; print "avgEta",avg}\''
  4) Fetch results:
     hdfs dfs -cat /out/dads-assignments/part-*

C) AWS EMR + S3 for scalable analytics
- When to use: You need to process large logs without managing Hadoop yourself.
- Steps:
  1) Upload the log to S3:
     aws s3 mb s3://YOUR-BUCKET
     aws s3 cp dispatch.log s3://YOUR-BUCKET/dads/logs/dispatch.log
  2) Create an EMR cluster (EMR on EC2) with Hadoop (or use EMR Serverless for Spark if preferred).
  3) Add an EMR Step using Hadoop Streaming to compute simple metrics (similar to the awk-based example above). For example, set:
     - Input: s3://YOUR-BUCKET/dads/logs/dispatch.log
     - Output: s3://YOUR-BUCKET/dads/out/assignments
     - Mapper (bash):
       awk -F"|" '/ASSIGNED/{eta=0; for(i=1;i<=NF;i++){gsub(/^ +| +$/,"",$i); if($i ~ /^etaMin=/){split($i,a,"="); eta=a[2]}}; print "assigned\t" (eta==0?"0":eta)}'
     - Reducer (bash):
       awk 'BEGIN{sum=0;cnt=0} {if(NF==2){sum+=int($2);cnt++}} END{avg=(cnt>0?sum/cnt:0); print "total",cnt; print "avgEta",avg}'
  4) After the step completes, read results from:
     aws s3 cp s3://YOUR-BUCKET/dads/out/assignments/part-00000 -

FAQ for AWS/MapReduce
- Do I need an AWS Load Balancer? No. The demo already uses a client-side round-robin LoadBalancer over the RMI endpoints.
- Can I run servers on different EC2 instances? Yes, but you must change code references of "localhost" to the correct hostnames and open the right ports (registry and RMI data ports). For a demo, keep them on one instance.
- Which regions/instance sizes? Any region; t3.small or t3.medium is plenty for the demo.
- Where are analytics results? For the built-in simulator: console output. For Hadoop/EMR: the output path (HDFS or S3) you choose.
