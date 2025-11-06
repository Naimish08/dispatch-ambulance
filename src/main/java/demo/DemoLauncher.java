package demo;

import ambulance_node.AmbulanceNode;
import dispatch_server.DispatchServer;
import dispatch_server.ServerUtils;
import utils.Constants;

import java.rmi.Naming;

public class DemoLauncher {
    // This class demonstrates a basic end-to-end scenario on a single machine with an interactive fault-tolerance moment.
    // Steps:
    // 1) Start 3 DispatchServer instances on ports from Constants.
    // 2) Start 5 AmbulanceNode heartbeat to server 0.
    // 3) Requests are now manual (via terminal or Postman) — no auto load generator.
    // 4) Mid-run, simulate a node failure by unbinding the RMI name on one server (so lookups fail → LB_FAIL).
    public static void main(String[] args) throws Exception {
        ServerUtils.log("DEMO_START | Starting 3 dispatch servers");
        // Start servers in background threads
        for (int i = 0; i < Constants.RMI_REGISTRY_PORTS.length; i++) {
            final int id = i;
            new Thread(() -> {
                try { DispatchServer.main(new String[]{String.valueOf(id)}); } catch (Exception ignored) {}
            }, "Server-" + i).start();
            Thread.sleep(500); // slight stagger
        }

        ServerUtils.log("DEMO_INFO | Starting 5 ambulance nodes sending heartbeats to server on port " + Constants.RMI_REGISTRY_PORTS[0]);
        // Start ambulances sending heartbeats to first server
        for (int i = 0; i < 5; i++) {
            String ambId = "AMB-" + (i + 1);
            double lat = 40.0 + i * 0.01;
            double lon = -74.0 - i * 0.01;
            AmbulanceNode node = new AmbulanceNode(ambId, lat, lon, "localhost", Constants.RMI_REGISTRY_PORTS[0]);
            new Thread(node, ambId).start();
        }

        // Wait for some heartbeats to populate state
        Thread.sleep(2000);

        ServerUtils.log("DEMO_INFO | Manual mode: send requests via terminal/Postman to http://localhost:8080/dispatch");
        // Give the system a brief moment before optional failure simulation
        Thread.sleep(700);

        // Simulate failure by unbinding one follower server (default: port 5199)
        int downPort = Constants.RMI_REGISTRY_PORTS.length > 1 ? Constants.RMI_REGISTRY_PORTS[1] : Constants.RMI_REGISTRY_PORTS[0];
        String url = "rmi://localhost:" + downPort + "/" + Constants.RMI_SERVICE_NAME;
        try {
            Naming.unbind(url); // from this point, Naming.lookup for this server will throw → LB_FAIL and REPLICATE_FAIL
            ServerUtils.log("DEMO_DOWN_SERVER | port=" + downPort + " | action=RMI unbind | expect=LB_FAIL on this port, requests continue on others");
        } catch (Exception e) {
            ServerUtils.log("DEMO_WARN | Failed to unbind server | port=" + downPort + " | err=" + e.getMessage());
        }

        // Let the system run a bit to observe failover
        Thread.sleep(3000);

        ServerUtils.log("DEMO_DONE | Check dispatch.log for LB_FAIL and LOAD_BALANCER entries showing failover. You can also run analytics.MapReduceSimulator for metrics.");
        System.out.println("Demo complete. Check dispatch.log and run analytics.MapReduceSimulator for metrics.");
    }
}
