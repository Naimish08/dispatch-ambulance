package gateway;

import client.Request;
import dispatch_server.DispatchService;
import utils.Constants;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.rmi.Naming;
import java.util.HashMap;
import java.util.Map;
import java.io.BufferedReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

public class HttpGateway {
    public static void main(String[] args) throws Exception {
        int httpPort = Integer.parseInt(getEnvOrDefault("HTTP_PORT", "8081"));
        String rmiHost = getEnvOrDefault("RMI_HOST", "localhost");
        int rmiPort = Integer.parseInt(getEnvOrDefault("RMI_PORT", String.valueOf(Constants.RMI_REGISTRY_PORTS[0])));

        HttpServer server = HttpServer.create(new InetSocketAddress(httpPort), 0);
        server.createContext("/health", exchange -> respond(exchange, 200, "OK"));
        server.createContext("/dispatch", new DispatchHandler(rmiHost, rmiPort));
        server.createContext("/analytics", new AnalyticsHandler());
        server.setExecutor(null);
        server.start();
        System.out.println("HTTP Gateway started on port " + httpPort + " -> RMI " + rmiHost + ":" + rmiPort);
    }

    static class DispatchHandler implements HttpHandler {
        private final String rmiHost;
        private final int rmiPort;
        DispatchHandler(String rmiHost, int rmiPort) {
            this.rmiHost = rmiHost;
            this.rmiPort = rmiPort;
        }
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            try {
                if (!exchange.getRequestMethod().equalsIgnoreCase("POST") && !exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                    respond(exchange, 405, "Method Not Allowed");
                    return;
                }

                Map<String, String> params = new HashMap<>();
                if (exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                    String query = exchange.getRequestURI().getRawQuery();
                    if (query != null) params.putAll(parseQuery(query));
                } else {
                    String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
                    String body = readAll(exchange.getRequestBody());
                    if (contentType != null && contentType.toLowerCase().contains("application/json")) {
                        params.putAll(parseSimpleJson(body));
                    } else if (contentType != null && contentType.toLowerCase().contains("application/x-www-form-urlencoded")) {
                        params.putAll(parseQuery(body));
                    } else {
                        // Try best-effort JSON parse
                        params.putAll(parseSimpleJson(body));
                    }
                }

                String requesterId = params.getOrDefault("requesterId", null);
                String latStr = params.get("latitude");
                if (latStr == null) latStr = params.get("lat");
                String lonStr = params.get("longitude");
                if (lonStr == null) lonStr = params.get("lon");

                if (requesterId == null || latStr == null || lonStr == null) {
                    respond(exchange, 400, "Missing required fields: requesterId, latitude/lat, longitude/lon");
                    return;
                }

                double latitude;
                double longitude;
                try {
                    latitude = Double.parseDouble(latStr);
                    longitude = Double.parseDouble(lonStr);
                } catch (NumberFormatException nfe) {
                    respond(exchange, 400, "Invalid latitude/longitude");
                    return;
                }

                try {
                    DispatchService svc = (DispatchService) Naming.lookup("rmi://" + rmiHost + ":" + rmiPort + "/" + Constants.RMI_SERVICE_NAME);
                    Request req = new Request(requesterId, latitude, longitude, System.currentTimeMillis());
                    String res = svc.requestAmbulance(req);
                    respond(exchange, 200, res);
                } catch (Exception e) {
                    respond(exchange, 502, "Upstream error: " + e.getMessage());
                }
            } catch (Exception e) {
                respond(exchange, 500, "Internal error: " + e.getMessage());
            }
        }
    }

    static class AnalyticsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                respond(exchange, 405, "Method Not Allowed");
                return;
            }
            Path logPath = Paths.get(Constants.LOG_FILE);
            if (!Files.exists(logPath)) {
                respondJson(exchange, 404, "{\"error\":\"dispatch.log not found\"}");
                return;
            }
            long total = 0;
            long etaSum = 0;
            Map<String, Integer> usage = new HashMap<>();
            try (BufferedReader br = Files.newBufferedReader(logPath, StandardCharsets.UTF_8)) {
                String line;
                while ((line = br.readLine()) != null) {
                    int firstPipe = line.indexOf('|');
                    if (firstPipe < 0) continue;
                    String rest = line.substring(firstPipe + 1).trim();
                    if (!rest.startsWith("ASSIGNED")) continue;
                    total++;
                    String[] parts = rest.split("\\|");
                    String amb = null;
                    Long eta = null;
                    for (String p : parts) {
                        p = p.trim();
                        if (p.startsWith("amb=")) amb = p.substring(4).trim();
                        if (p.startsWith(" etaMin=")) {
                            try { eta = Long.parseLong(p.substring(8).trim()); } catch (Exception ignored) {}
                        } else if (p.startsWith("etaMin=")) {
                            try { eta = Long.parseLong(p.substring(7).trim()); } catch (Exception ignored) {}
                        }
                    }
                    if (eta != null) etaSum += eta;
                    if (amb != null && !amb.isEmpty()) usage.put(amb, usage.getOrDefault(amb, 0) + 1);
                }
            } catch (IOException ioe) {
                respondJson(exchange, 500, "{\"error\":\"" + escapeJson(ioe.getMessage()) + "\"}");
                return;
            }
            double avg = total > 0 ? (double) etaSum / total : 0.0;
            StringBuilder json = new StringBuilder();
            json.append("{\"totalDispatches\":").append(total)
                .append(",\"avgEtaMin\":").append(String.format(Locale.US, "%.2f", avg))
                .append(",\"usage\":{");
            boolean first = true;
            for (Map.Entry<String, Integer> e : usage.entrySet()) {
                if (!first) json.append(",");
                first = false;
                json.append("\"").append(escapeJson(e.getKey())).append("\":").append(e.getValue());
            }
            json.append("}}");
            respondJson(exchange, 200, json.toString());
        }
    }

    private static String readAll(InputStream is) throws IOException {
        byte[] buf = is.readAllBytes();
        return new String(buf, StandardCharsets.UTF_8);
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> out = new HashMap<>();
        for (String part : query.split("&")) {
            if (part.isEmpty()) continue;
            String[] kv = part.split("=", 2);
            String k = urlDecode(kv[0]);
            String v = kv.length > 1 ? urlDecode(kv[1]) : "";
            out.put(k, v);
        }
        return out;
    }

    // Very naive JSON parser for flat string/double fields only
    private static Map<String, String> parseSimpleJson(String body) {
        Map<String, String> out = new HashMap<>();
        if (body == null) return out;
        String s = body.trim();
        if (s.startsWith("{") && s.endsWith("}")) {
            s = s.substring(1, s.length() - 1).trim();
            String[] parts = s.split(",");
            for (String p : parts) {
                String[] kv = p.split(":", 2);
                if (kv.length < 2) continue;
                String key = stripQuotes(kv[0].trim());
                String val = kv[1].trim();
                val = stripQuotes(val);
                out.put(key, val);
            }
        }
        return out;
    }

    private static String stripQuotes(String s) {
        s = s.trim();
        if (s.startsWith("\"") && s.endsWith("\"")) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }

    private static String urlDecode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    private static void respond(HttpExchange exchange, int code, String msg) throws IOException {
        byte[] bytes = msg.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void respondJson(HttpExchange exchange, int code, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int)c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    private static String getEnvOrDefault(String name, String def) {
        String v = System.getenv(name);
        return v == null || v.isEmpty() ? def : v;
    }
}
