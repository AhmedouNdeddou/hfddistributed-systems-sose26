package ccu;

import org.junit.jupiter.api.Test;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class PerformanceTest {

    @Test
    public void performanceTest() throws Exception {
        // Konfiguration
        int totalRequests = 200;
        int concurrency = 10;
        String endpoint = "http://localhost:8080/sensors";

        ExecutorService pool = Executors.newFixedThreadPool(concurrency);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger totalTimeMillis = new AtomicInteger(0);

        long startOverall = System.currentTimeMillis();

        for (int i = 0; i < totalRequests; i++) {
            pool.submit(() -> {
                try {
                    long start = System.nanoTime();
                    URL url = new URL(endpoint);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(2000);
                    conn.setReadTimeout(2000);
                    int code = conn.getResponseCode();
                    long duration = System.nanoTime() - start;
                    totalTimeMillis.addAndGet((int) (duration / 1_000_000));
                    if (code == 200) {
                        successCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    // Fehler ignorieren
                }
            });
        }

        pool.shutdown();
        pool.awaitTermination(30, TimeUnit.SECONDS);
        long endOverall = System.currentTimeMillis();

        // Auswertung
        double totalTimeSec = (endOverall - startOverall) / 1000.0;
        double avgResponseTime = totalTimeMillis.get() / (double) Math.max(1, successCount.get());
        double reqPerSec = totalRequests / totalTimeSec;

        System.out.println("=== PERFORMANCE TEST ===");
        System.out.println("Endpunkt: " + endpoint);
        System.out.println("Requests gesamt: " + totalRequests);
        System.out.println("Erfolgreich: " + successCount.get());
        System.out.println("Fehlgeschlagen: " + (totalRequests - successCount.get()));
        System.out.println("Dauer gesamt: " + (endOverall - startOverall) + " ms");
        System.out.println("Requests/Sekunde: " + String.format("%.2f", reqPerSec));
        System.out.println("Ø Antwortzeit: " + String.format("%.1f", avgResponseTime) + " ms");

        // Assertion: mindestens 95% erfolgreich
        assertTrue(successCount.get() >= totalRequests * 0.95, "Zu viele Fehler!");
    }
}