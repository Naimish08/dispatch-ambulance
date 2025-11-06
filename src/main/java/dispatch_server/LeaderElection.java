package dispatch_server;

import utils.Constants;

import java.rmi.Naming;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LeaderElection {
    private static volatile Integer leaderPort = null;

    public static synchronized void ensureLeader(int myId, int myPort, List<Integer> peerPorts) {
        boolean needElection = (leaderPort == null) || !ping(leaderPort);
        String reason = (leaderPort == null) ? "no-current-leader" : "leader-unreachable";
        if (needElection) {
            List<Integer> candidates = new ArrayList<>(peerPorts);
            candidates.add(myPort);

            List<Integer> alive = new ArrayList<>();
            List<Integer> down = new ArrayList<>();
            for (int p : candidates) {
                if (ping(p)) alive.add(p); else down.add(p);
            }

            int chosen;
            if (!alive.isEmpty()) {
                chosen = Collections.max(alive);
            } else {
                // Fallback: assume self will be up shortly if bind race; will stabilize on next ticks
                chosen = myPort;
                reason = reason + ", fallback-self";
            }

            if (leaderPort == null || leaderPort != chosen) {
                ServerUtils.log("ELECTION | reason=" + reason + " | candidates=" + toListString(candidates) +
                        " | alive=" + toListString(alive) + " | down=" + toListString(down) + " | chosen=" + chosen +
                        " | rule=highest-alive-port");
                leaderPort = chosen;
                ServerUtils.log("LEADER_ELECTED | leaderPort=" + leaderPort);
            }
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

    private static String toListString(List<Integer> list) {
        if (list == null || list.isEmpty()) return "[]";
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            sb.append(list.get(i));
            if (i < list.size() - 1) sb.append(',');
        }
        sb.append(']');
        return sb.toString();
    }
}
