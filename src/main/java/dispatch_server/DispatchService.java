package dispatch_server;

import client.Request;
import ambulance_node.Heartbeat;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.Map;

public interface DispatchService extends Remote {
    // Client requests an ambulance; returns assignment details
    String requestAmbulance(Request request) throws RemoteException;

    // Ambulance nodes send heartbeats
    void receiveHeartbeat(Heartbeat heartbeat) throws RemoteException;

    // Server-to-server replication of ambulance states
    void replicateAmbulanceState(Map<String, Heartbeat> state, long version) throws RemoteException;

    // For clock synchronization
    long currentTimeMillis() throws RemoteException;

    // Leader election hooks
    int getServerId() throws RemoteException;
    boolean isAlive() throws RemoteException;
}
