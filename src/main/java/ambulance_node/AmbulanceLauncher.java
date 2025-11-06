package ambulance_node;

import utils.Constants;

public class AmbulanceLauncher {
    public static void main(String[] args) {
        if (args.length < 4) {
            System.out.println("Usage: java -cp out ambulance_node.AmbulanceLauncher <ambulanceId> <latitude> <longitude> <serverHost> <serverPort>");
            System.out.println("Example: java -cp out ambulance_node.AmbulanceLauncher AMB-1 40.1 -74.05 localhost 5099");
            System.exit(1);
        }
        
        String ambulanceId = args[0];
        double latitude = Double.parseDouble(args[1]);
        double longitude = Double.parseDouble(args[2]);
        String serverHost = args[3];
        int serverPort = Integer.parseInt(args[4]);
        
        AmbulanceNode node = new AmbulanceNode(ambulanceId, latitude, longitude, serverHost, serverPort);
        System.out.println("Starting ambulance node: " + ambulanceId + " at (" + latitude + ", " + longitude + ")");
        System.out.println("Sending heartbeats to server: " + serverHost + ":" + serverPort);
        Thread thread = new Thread(node, ambulanceId);
        thread.setDaemon(false);
        thread.start();
        try {
            thread.join(); // Keep the main thread alive
        } catch (InterruptedException e) {
            System.out.println("Ambulance node interrupted");
        }
    }
}

