package dispatch_server;

import utils.Constants;

import java.rmi.Naming;
import java.util.ArrayList;
import java.util.List;

public class LeaderElection {
    private static volatile Integer leaderPort = null;

    public static synchronized void ensureLeader(int myId, int myPort, List<Integer> peerPorts) {
        // If no leader or leader down, run bully election: highest port wins
        if (leaderPort == null || !ping(leaderPort)) {
            List<Integer> candidates = new ArrayList<>(peerPorts);
            candidates.add(myPort);
            int best = -1;
            for (int p : candidates) best = Math.max(best, p);
            leaderPort = best;
            ServerUtils.log("LEADER_ELECTED | leaderPort=" + leaderPort);
        }
        // Periodic log to show leader alive
        if (myPort == leaderPort) {
            ServerUtils.log("LEADER_HEARTBEAT | leaderPort=" + leaderPort);
        }
    }

    public static boolean isLeader(int myPort) {
        return leaderPort != null && leaderPort == myPort;
    }

    private static boolean ping(int port) {
        try {
            DispatchService svc = (DispatchService) Naming.lookup("rmi://localhost:" + port + "/" + Constants.RMI_SERVICE_NAME);
            return svc.isAlive();
        } catch (Exception e) {
            return false;
        }
    }
}
