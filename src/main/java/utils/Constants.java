package utils;

public class Constants {
    // Default RMI settings
    public static final String RMI_SERVICE_NAME = "DispatchService";
    public static final int[] RMI_REGISTRY_PORTS = { 5099, 5199, 5299 };

    // Leader election timeouts (ms)
    public static final long ELECTION_TIMEOUT_MS = 3000;
    public static final long HEARTBEAT_INTERVAL_MS = 2000;
    public static final long AMBULANCE_HEARTBEAT_MS = 1500;
    public static final long CLOCK_SYNC_INTERVAL_MS = 5000;

    // Zones (simple demo)
    public static final String[] ZONES = { "NORTH", "SOUTH", "EAST", "WEST", "CENTRAL" };

    // Logging
    public static final String LOG_FILE = "dispatch.log";
}
