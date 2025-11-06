package dispatch_server;

import ambulance_node.Heartbeat;
import utils.Constants;

import java.rmi.Naming;
import java.util.List;
import java.util.Map;

public class ReplicationManager {
    public static void replicateToPeers(Map<String, Heartbeat> state, long version, List<Integer> peerPorts) {
        for (int port : peerPorts) {
            try {
                DispatchService peer = (DispatchService) Naming.lookup("rmi://localhost:" + port + "/" + Constants.RMI_SERVICE_NAME);
                peer.replicateAmbulanceState(state, version);
                ServerUtils.log("REPLICATE_SEND | toPort=" + port + " | version=" + version + " | entries=" + state.size());
            } catch (Exception e) {
                ServerUtils.log("REPLICATE_FAIL | toPort=" + port + " | version=" + version + " | entries=" + state.size() + " | err=" + e.getMessage() + " | hint=peer_down_or_unbound | action=will_retry_on_next_state_change");
            }
        }
    }
}
