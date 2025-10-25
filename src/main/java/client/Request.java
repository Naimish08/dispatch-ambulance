package client;

import java.io.Serializable;

public class Request implements Serializable {
    private static final long serialVersionUID = 1L;

    public final String requesterId; // citizen or hospital id
    public final double latitude;
    public final double longitude;
    public final long timestamp;

    public Request(String requesterId, double latitude, double longitude, long timestamp) {
        this.requesterId = requesterId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.timestamp = timestamp;
    }

    @Override
    public String toString() {
        return "Request{" +
                "requesterId='" + requesterId + '\'' +
                ", latitude=" + latitude +
                ", longitude=" + longitude +
                ", timestamp=" + timestamp +
                '}';
    }
}
