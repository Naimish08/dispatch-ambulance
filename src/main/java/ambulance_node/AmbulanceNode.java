package ambulance_node;

import dispatch_server.DispatchService;
import utils.Constants;

import java.rmi.Naming;

public class AmbulanceNode implements Runnable {
    private final String ambulanceId;
    private volatile double latitude;
    private volatile double longitude;
    private volatile boolean available = true;
    private final String serverHost;
    private final int serverPort;

    public AmbulanceNode(String ambulanceId, double latitude, double longitude, String serverHost, int serverPort) {
        this.ambulanceId = ambulanceId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.serverHost = serverHost;
        this.serverPort = serverPort;
    }

    public void setLocation(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    @Override
    public void run() {
        while (true) {
            try {
                DispatchService service = (DispatchService) Naming.lookup("rmi://" + serverHost + ":" + serverPort + "/" + Constants.RMI_SERVICE_NAME);
                Heartbeat hb = new Heartbeat(ambulanceId, latitude, longitude, available, System.currentTimeMillis());
                service.receiveHeartbeat(hb);
                Thread.sleep(Constants.AMBULANCE_HEARTBEAT_MS);
            } catch (Exception e) {
                System.err.println("AmbulanceNode(" + ambulanceId + ") heartbeat failed: " + e.getMessage());
                try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
            }
        }
    }
}
