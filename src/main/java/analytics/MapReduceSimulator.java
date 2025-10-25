package analytics;

import utils.Constants;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MapReduceSimulator {
    public static void main(String[] args) {
        List<LogParser.Entry> entries = LogParser.read(Constants.LOG_FILE);
        // Metrics:
        // - Total dispatches (ASSIGNED lines)
        // - Average ETA minutes
        // - Ambulance usage per id (count ASSIGNED by amb)
        int total = 0;
        long etaSum = 0;
        Map<String, Integer> usage = new HashMap<>();

        for (LogParser.Entry e : entries) {
            String line = e.line;
            if (line.startsWith("ASSIGNED")) {
                total++;
                // parse etaMin and amb
                String[] parts = line.split("\\|");
                String amb = null;
                Long eta = null;
                for (String p : parts) {
                    p = p.trim();
                    if (p.startsWith("amb=")) amb = p.substring(4);
                    if (p.startsWith(" etaMin=")) {
                        try { eta = Long.parseLong(p.substring(8).trim()); } catch (Exception ignored) {}
                    } else if (p.startsWith("etaMin=")) {
                        try { eta = Long.parseLong(p.substring(7).trim()); } catch (Exception ignored) {}
                    }
                }
                if (eta != null) etaSum += eta;
                if (amb != null) usage.put(amb, usage.getOrDefault(amb, 0) + 1);
            }
        }
        double avgEta = total > 0 ? (double) etaSum / total : 0.0;
        System.out.println("ANALYTICS | totalDispatches=" + total + " | avgEtaMin=" + String.format("%.2f", avgEta));
        for (Map.Entry<String, Integer> u : usage.entrySet()) {
            System.out.println("USAGE | amb=" + u.getKey() + " | count=" + u.getValue());
        }
    }
}
