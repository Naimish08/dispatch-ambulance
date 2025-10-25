package ambulance_node;

import java.io.Serializable;

public class Heartbeat implements Serializable {
    private static final long serialVersionUID = 1L;

    public final String ambulanceId;
    public final double latitude;
    public final double longitude;
    public final boolean available;
    public final long timestamp;

    public Heartbeat(String ambulanceId, double latitude, double longitude, boolean available, long timestamp) {
        this.ambulanceId = ambulanceId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.available = available;
        this.timestamp = timestamp;
    }

    @Override
    public String toString() {
        return "Heartbeat{" +
                "ambulanceId='" + ambulanceId + '\'' +
                ", latitude=" + latitude +
                ", longitude=" + longitude +
                ", available=" + available +
                ", timestamp=" + timestamp +
                '}';
    }
}
