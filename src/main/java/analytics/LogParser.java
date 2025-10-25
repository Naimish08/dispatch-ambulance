package analytics;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;

public class LogParser {
    public static class Entry {
        public final long ts;
        public final String line;
        public Entry(long ts, String line) { this.ts = ts; this.line = line; }
    }

    public static List<Entry> read(String path) {
        List<Entry> entries = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String s;
            while ((s = br.readLine()) != null) {
                int sep = s.indexOf("|");
                if (sep > 0) {
                    long ts = Long.parseLong(s.substring(0, sep).trim());
                    String rest = s.substring(sep + 1).trim();
                    entries.add(new Entry(ts, rest));
                }
            }
        } catch (Exception ignored) { }
        return entries;
    }
}
