package demo;

import ambulance_node.AmbulanceNode;
import client.ClientApp;
import dispatch_server.DispatchServer;
import utils.Constants;

public class DemoLauncher {
    // This class demonstrates a basic end-to-end scenario on a single machine.
    // Steps:
    // 1) Start 3 DispatchServer instances on ports from Constants.
    // 2) Start 5 AmbulanceNode heartbeat to server 0.
    // 3) Run ClientApp to send 10 requests via LoadBalancer.
    public static void main(String[] args) throws Exception {
        // Start servers in background threads
        for (int i = 0; i < Constants.RMI_REGISTRY_PORTS.length; i++) {
            final int id = i;
            new Thread(() -> {
                try { DispatchServer.main(new String[]{String.valueOf(id)}); } catch (Exception ignored) {}
            }, "Server-" + i).start();
            Thread.sleep(500); // slight stagger
        }

        // Start ambulances sending heartbeats to first server
        for (int i = 0; i < 5; i++) {
            String ambId = "AMB-" + (i + 1);
            double lat = 40.0 + i * 0.01;
            double lon = -74.0 - i * 0.01;
            AmbulanceNode node = new AmbulanceNode(ambId, lat, lon, "localhost", Constants.RMI_REGISTRY_PORTS[0]);
            new Thread(node, ambId).start();
        }

        // Wait for some heartbeats to populate state
        Thread.sleep(3000);

        // Run client app to dispatch requests
        ClientApp.main(new String[0]);

        // Wait a bit and then exit
        Thread.sleep(3000);
        System.out.println("Demo complete. Check dispatch.log and run analytics.MapReduceSimulator for metrics.");
    }
}
