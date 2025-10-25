package dispatch_server;

import utils.Constants;

import java.rmi.Naming;
import java.util.List;

public class ClockSync {
    // Simple Cristian-like: query peers and log offset; no actual system clock changes
    public static void performSyncWithPeers(int myPort, List<Integer> peerPorts) {
        long t0 = System.currentTimeMillis();
        long bestOffset = 0;
        long samples = 0;
        for (int port : peerPorts) {
            try {
                DispatchService peer = (DispatchService) Naming.lookup("rmi://localhost:" + port + "/" + Constants.RMI_SERVICE_NAME);
                long t1 = System.currentTimeMillis();
                long peerTime = peer.currentTimeMillis();
                long t2 = System.currentTimeMillis();
                long rtt = (t2 - t1);
                long offset = (peerTime + rtt / 2) - t2;
                bestOffset += offset;
                samples++;
            } catch (Exception ignored) { }
        }
        if (samples > 0) {
            long avgOffset = bestOffset / samples;
            ServerUtils.log("CLOCK_SYNC | myPort=" + myPort + " | avgOffsetMs=" + avgOffset + " | samples=" + samples);
        }
    }
}
