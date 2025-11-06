package dispatch_server;

import ambulance_node.Heartbeat;
import client.Request;
import utils.Constants;

import java.rmi.AlreadyBoundException;
import java.rmi.Naming;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class DispatchServer extends UnicastRemoteObject implements DispatchService {
    private final int serverId; // index in Constants.RMI_REGISTRY_PORTS
    private final int port;

    // Ambulance state map
    private final Map<String, Heartbeat> ambulanceState = new ConcurrentHashMap<>();
    private volatile long stateVersion = 0L;

    // Peers
    private final List<Integer> peerPorts = new ArrayList<>();

    // Scheduling
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(4);

    protected DispatchServer(int serverId) throws RemoteException {
        super();
        this.serverId = serverId;
        this.port = Constants.RMI_REGISTRY_PORTS[serverId];
        for (int i = 0; i < Constants.RMI_REGISTRY_PORTS.length; i++) {
            if (i != serverId) peerPorts.add(Constants.RMI_REGISTRY_PORTS[i]);
        }
        // Start periodic tasks
        scheduler.scheduleAtFixedRate(this::clockSyncTick, 3, Constants.CLOCK_SYNC_INTERVAL_MS, TimeUnit.MILLISECONDS);
        scheduler.scheduleAtFixedRate(this::leaderHealthCheck, 2, Constants.HEARTBEAT_INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    // RMI methods
    @Override
    public synchronized String requestAmbulance(Request request) throws RemoteException {
        // Find nearest available ambulance
        Heartbeat best = null;
        double bestDist = Double.MAX_VALUE;
        for (Heartbeat hb : ambulanceState.values()) {
            if (!hb.available) continue;
            double d = ServerUtils.distanceKm(request.latitude, request.longitude, hb.latitude, hb.longitude);
            if (d < bestDist) {
                bestDist = d;
                best = hb;
            }
        }
        String result;
        if (best == null) {
            result = "No available ambulances";
            ServerUtils.log("ASSIGNMENT_FAIL | req=" + request.requesterId);
        } else {
            // Mark ambulance as busy locally
            Heartbeat updated = new Heartbeat(best.ambulanceId, best.latitude, best.longitude, false, System.currentTimeMillis());
            ambulanceState.put(best.ambulanceId, updated);
            stateVersion++;
            replicateAsync();
            long etaMinutes = Math.max(1, Math.round(bestDist / 0.6)); // assume 36 km/h
            result = String.format("Assigned %s, ETA %d min, distance %.2f km", best.ambulanceId, etaMinutes, bestDist);
            ServerUtils.log("ASSIGNED | req=" + request.requesterId + " | amb=" + best.ambulanceId + " | etaMin=" + etaMinutes + " | distKm=" + String.format("%.2f", bestDist));
        }
        return result;
    }

    @Override
    public void receiveHeartbeat(Heartbeat heartbeat) throws RemoteException {
        ambulanceState.put(heartbeat.ambulanceId, heartbeat);
        stateVersion++;
        ServerUtils.log("HEARTBEAT | " + heartbeat);
        replicateAsync();
    }

    @Override
    public synchronized void replicateAmbulanceState(Map<String, Heartbeat> state, long version) throws RemoteException {
        if (version > this.stateVersion) {
            this.ambulanceState.clear();
            this.ambulanceState.putAll(state);
            this.stateVersion = version;
            ServerUtils.log("REPLICATE_APPLY | myPort=" + port + " | version=" + version + " | entries=" + state.size());
        } else {
            ServerUtils.log("REPLICATE_IGNORE | myPort=" + port + " | incomingVersion=" + version + " | localVersion=" + this.stateVersion + " | reason=stale_or_duplicate");
        }
    }

    @Override
    public long currentTimeMillis() throws RemoteException {
        return System.currentTimeMillis();
    }

    @Override
    public int getServerId() throws RemoteException {
        return serverId;
    }

    @Override
    public boolean isAlive() throws RemoteException {
        return true;
    }

    private void replicateAsync() {
        final Map<String, Heartbeat> snapshot = new HashMap<>(ambulanceState);
        final long version = stateVersion;
        scheduler.execute(() -> ReplicationManager.replicateToPeers(snapshot, version, peerPorts));
    }

    private void clockSyncTick() {
        ClockSync.performSyncWithPeers(port, peerPorts);
    }

    private void leaderHealthCheck() {
        LeaderElection.ensureLeader(serverId, port, peerPorts);
    }

    // Bootstrap
    public static void main(String[] args) throws Exception {
        int serverId = 0;
        if (args.length > 0) serverId = Integer.parseInt(args[0]);
        int port = Constants.RMI_REGISTRY_PORTS[serverId];
        try {
            LocateRegistry.createRegistry(port);
        } catch (RemoteException e) {
            // registry may already be running
        }
        DispatchServer server = new DispatchServer(serverId);
        String url = "rmi://localhost:" + port + "/" + Constants.RMI_SERVICE_NAME;
        try {
            Naming.bind(url, server);
        } catch (AlreadyBoundException abe) {
            Naming.rebind(url, server);
        }
        ServerUtils.log("SERVER_STARTED | id=" + serverId + " | port=" + port);
        // Keep running
        Thread.currentThread().join();
    }
}
