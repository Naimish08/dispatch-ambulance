package client;

import dispatch_server.LoadBalancer;
import utils.Constants;

import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ClientApp {
    public static void main(String[] args) throws Exception {
        // Simple demo client that fires requests via LoadBalancer
        LoadBalancer lb = new LoadBalancer("localhost", Constants.RMI_REGISTRY_PORTS);
        ExecutorService pool = Executors.newFixedThreadPool(4);
        Random rnd = new Random();

        for (int i = 0; i < 10; i++) {
            int id = i;
            pool.submit(() -> {
                try {
                    double lat = 40 + rnd.nextDouble();
                    double lon = -74 + rnd.nextDouble();
                    Request req = new Request("REQ-" + id, lat, lon, System.currentTimeMillis());
                    String res = lb.dispatch(req);
                    System.out.println("CLIENT_RES | " + req.requesterId + " -> " + res);
                } catch (Exception e) {
                    System.err.println("Client error: " + e.getMessage());
                }
            });
        }

        pool.shutdown();
        // Wait a bit for tasks to complete
        Thread.sleep(3000);
    }
}
