package dispatch_server;

import client.Request;
import utils.Constants;

import java.rmi.Naming;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

public class LoadBalancer {
    private final String host;
    private final int[] ports;
    private final AtomicInteger rrIndex = new AtomicInteger(0);

    public LoadBalancer(String host, int[] ports) {
        this.host = host;
        this.ports = Arrays.copyOf(ports, ports.length);
    }

    public String dispatch(Request request) {
        int start = rrIndex.getAndIncrement();
        for (int i = 0; i < ports.length; i++) {
            int idx = (start + i) % ports.length;
            int port = ports[idx];
            try {
                DispatchService svc = (DispatchService) Naming.lookup("rmi://" + host + ":" + port + "/" + Constants.RMI_SERVICE_NAME);
                String res = svc.requestAmbulance(request);
                ServerUtils.log("LOAD_BALANCER | port=" + port + " | req=" + request.requesterId + " | attempt=" + (i+1) + "/" + ports.length + " | res=" + res);
                return res;
            } catch (Exception e) {
                ServerUtils.log("LB_FAIL | port=" + port + " | req=" + request.requesterId + " | attempt=" + (i+1) + "/" + ports.length + " | err=" + e.getMessage() + " | action=retry_next");
            }
        }
        ServerUtils.log("LB_GIVEUP | req=" + request.requesterId + " | triedPorts=" + Arrays.toString(ports) + " | result=All servers unavailable");
        return "All servers unavailable";
    }
}
