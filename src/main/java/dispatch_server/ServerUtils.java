package dispatch_server;

import utils.Constants;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;

public class ServerUtils {
    private static final AtomicLong COUNTER = new AtomicLong();

    public static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371.0; // km
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat/2) * Math.sin(dLat/2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLon/2) * Math.sin(dLon/2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
        return R * c;
    }

    public static void log(String message) {
        String line = String.format("%d | %s", Instant.now().toEpochMilli(), message);
        System.out.println(line);
        try (PrintWriter pw = new PrintWriter(new FileWriter(Constants.LOG_FILE, true))) {
            pw.println(line);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static long nextId() {
        return COUNTER.incrementAndGet();
    }
}
