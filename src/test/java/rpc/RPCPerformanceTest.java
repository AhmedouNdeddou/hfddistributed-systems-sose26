package rpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RPCPerformanceTest {

    private SensorServer server;
    private ManagedChannel channel;
    private rpc.SensorServiceGrpc.SensorServiceBlockingStub stub;

    @BeforeEach
    void setUp() throws Exception {
        // Temporäres Verzeichnis für Testdaten erstellen
        String tempDir = System.getProperty("java.io.tmpdir") + "/grpc-test";
        new File(tempDir).mkdirs();

        // Umgebungsvariable für den Speicherpfad setzen (falls dein Code das unterstützt)
        // Oder: Verwende einen anderen Server, der ein eigenes Storage-Objekt mit anderem Pfad hat
        server = new SensorServer(9091);  // anderer Port für Tests
        server.start();

        channel = ManagedChannelBuilder
                .forAddress("localhost", 9091)
                .usePlaintext()
                .build();
        stub = SensorServiceGrpc.newBlockingStub(channel);
        Thread.sleep(1000);
    }

    @AfterEach
    void tearDown() {
        if (channel != null) {
            channel.shutdown();
        }
        if (server != null) {
            server.stop();
        }
    }

    @Test
    void performanceTest() {
        int totalRequests = 100;
        int concurrency = 10;

        ExecutorService pool = Executors.newFixedThreadPool(concurrency);
        AtomicInteger successCount = new AtomicInteger(0);

        long startTime = System.currentTimeMillis();

        for (int i = 0; i < totalRequests; i++) {
            pool.submit(() -> {
                try {
                    SensorServiceOuterClass.SensorData data = SensorServiceOuterClass.SensorData.newBuilder()
                            .setSensorId("Perf-" + System.nanoTime())
                            .setType("Speed")
                            .setValue(50 + Math.random() * 50)
                            .setUnit("km/h")
                            .setTimestamp(java.time.LocalDateTime.now().toString())
                            .build();

                    SensorServiceOuterClass.SensorUpdateRequest request = SensorServiceOuterClass.SensorUpdateRequest.newBuilder()
                            .addData(data)
                            .build();

                    SensorServiceOuterClass.SensorUpdateResponse response = stub.sendSensorData(request);
                    if (response.getSuccess()) {
                        successCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    // Fehler ignorieren
                }
            });
        }

        pool.shutdown();
        try {
            pool.awaitTermination(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            // Ignorieren
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        System.out.println("=== gRPC Performance Test ===");
        System.out.println("Requests: " + totalRequests);
        System.out.println("Erfolgreich: " + successCount.get());
        System.out.println("Dauer: " + duration + " ms");
        System.out.println("Durchsatz: " + (totalRequests * 1000.0 / duration) + " req/s");

        assertTrue(successCount.get() > totalRequests * 0.9, "Zu viele Fehler!");
    }
}