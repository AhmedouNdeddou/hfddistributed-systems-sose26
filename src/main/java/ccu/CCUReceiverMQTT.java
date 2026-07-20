package ccu;

import common.SensorData;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.grpc.ManagedChannelBuilder;
import org.eclipse.paho.client.mqttv3.*;
import rpc.SensorServiceGrpc;
import rpc.SensorServiceOuterClass.SensorUpdateRequest;
import rpc.SensorServiceOuterClass.SensorUpdateResponse;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class CCUReceiverMQTT {

    public static void main(String[] args) throws Exception {
        int httpPort = 8081; // Anderer Port für MQTT-Version (um Konflikte zu vermeiden)
        Logger logger = Logger.getLogger(CCUReceiverMQTT.class.getName());

        // ===== 1. Datenstrukturen =====
        ConcurrentHashMap<String, SensorData> cache = new ConcurrentHashMap<>();
        ConcurrentHashMap<String, List<SensorData>> history = new ConcurrentHashMap<>();
        ObjectMapper mapper = new ObjectMapper();
        mapper.findAndRegisterModules();
        mapper.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        // ===== 2. HTTP-Server starten =====
        Executors.newSingleThreadExecutor().submit(() -> {
            startHttpServer(httpPort, cache, history, mapper, logger);
        });

        // ===== 3. MQTT-Client =====
        String broker = System.getenv().getOrDefault("MQTT_BROKER", "tcp://localhost:1883");
        String clientId = "ccu-mqtt-" + System.currentTimeMillis();

        try (MqttClient mqttClient = new MqttClient(broker, clientId)) {
            MqttConnectOptions options = new MqttConnectOptions();
            options.setCleanSession(true);
            mqttClient.connect(options);
            logger.info("Connected to MQTT broker: " + broker);

            // ===== 4. MQTT-Callback =====
            mqttClient.setCallback(new MqttCallback() {
                @Override
                public void connectionLost(Throwable cause) {
                    logger.warning("MQTT connection lost: " + cause.getMessage());
                }

                @Override
                public void messageArrived(String topic, MqttMessage message) {
                    try {
                        String json = new String(message.getPayload(), StandardCharsets.UTF_8);
                        SensorData data = mapper.readValue(json, SensorData.class);
                        String sensorId = data.getSensorId();

                        cache.put(sensorId, data);
                        history.computeIfAbsent(sensorId, k -> new CopyOnWriteArrayList<>()).add(data);

                        System.out.println("MQTT received from topic: " + topic
                                + " | SensorId: " + sensorId
                                + " | Type: " + data.getType()
                                + " | Value: " + data.getValue()
                                + " " + data.getUnit()
                                + " | Timestamp: " + data.getTimestamp());

                    } catch (Exception e) {
                        logger.log(Level.SEVERE, "Error processing MQTT message", e);
                    }
                }

                @Override
                public void deliveryComplete(IMqttDeliveryToken token) {
                    // Nicht verwendet
                }
            });

            // ===== TEST: gRPC manuell auslösen =====
            Executors.newSingleThreadScheduledExecutor().scheduleAtFixedRate(() -> {
                try {
                    System.out.println("🔥 gRPC-Client läuft... Cache-Größe: " + cache.size());
                    if (cache.isEmpty()) {
                        System.out.println("⚠️ Cache ist leer – sende nichts.");
                        return;
                    }
                    // ... dein gRPC-Code
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }, 5, 5, TimeUnit.SECONDS);

            // ===== 5. Auf Topics subscriben =====
            mqttClient.subscribe("sensors/#");
            logger.info("Subscribed to: sensors/#");

            System.out.println("CCU MQTT listening on broker: " + broker);
            System.out.println("Native HTTP server running on port " + httpPort);

            // ===== 6. NEU: gRPC-Client (Aufgabe 2) =====
            String rpcHost = System.getenv().getOrDefault("RPC_HOST", "localhost");
            int rpcPort = Integer.parseInt(System.getenv().getOrDefault("RPC_PORT", "9090"));

            Executors.newSingleThreadScheduledExecutor().scheduleAtFixedRate(() -> {
                try {
                    var channel = ManagedChannelBuilder
                            .forAddress(rpcHost, rpcPort)
                            .usePlaintext()
                            .build();
                    var stub = SensorServiceGrpc.newBlockingStub(channel);

                    SensorUpdateRequest.Builder requestBuilder = SensorUpdateRequest.newBuilder();
                    for (SensorData data : cache.values()) {
                        rpc.SensorServiceOuterClass.SensorData.Builder protoData =
                                rpc.SensorServiceOuterClass.SensorData.newBuilder()
                                        .setSensorId(data.getSensorId())
                                        .setType(data.getType())
                                        .setValue(data.getValue())
                                        .setUnit(data.getUnit())
                                        .setTimestamp(data.getTimestamp().toString());
                        requestBuilder.addData(protoData);
                    }

                    if (requestBuilder.getDataCount() > 0) {
                        SensorUpdateResponse response = stub.sendSensorData(requestBuilder.build());
                        if (response.getSuccess()) {
                            logger.info("gRPC: " + response.getReceivedCount() + " Daten gesendet");
                        } else {
                            logger.warning("gRPC-Fehler: " + response.getMessage());
                        }
                    }
                    channel.shutdown();

                } catch (Exception e) {
                    logger.log(Level.WARNING, "gRPC-Client-Fehler", e);
                }
            }, 5, 5, TimeUnit.SECONDS);

            // ===== 7. Warten =====
            Thread.currentThread().join();

        } catch (MqttException e) {
            logger.severe("MQTT error: " + e.getMessage());
        }
    }

    // ===== HTTP-Server =====
    private static void startHttpServer(
            int httpPort,
            ConcurrentHashMap<String, SensorData> cache,
            ConcurrentHashMap<String, List<SensorData>> history,
            ObjectMapper mapper,
            Logger logger
    ) {
        try (ServerSocket serverSocket = new ServerSocket(httpPort)) {
            System.out.println("Native HTTP server running on port " + httpPort);
            while (true) {
                Socket client = serverSocket.accept();
                Executors.newSingleThreadExecutor().submit(() -> {
                    try {
                        handleHttpClient(client, cache, history, mapper);
                    } catch (Exception e) {
                        logger.log(Level.SEVERE, "HTTP client error", e);
                    }
                });
            }
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Cannot start HTTP server", e);
        }
    }

    private static void handleHttpClient(
            Socket client,
            ConcurrentHashMap<String, SensorData> cache,
            ConcurrentHashMap<String, List<SensorData>> history,
            ObjectMapper mapper
    ) throws IOException {
        try (
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8)
                );
                OutputStream output = client.getOutputStream()
        ) {
            String requestLine = reader.readLine();
            if (requestLine == null || requestLine.isEmpty()) {
                return;
            }
            String line;
            while ((line = reader.readLine()) != null && !line.isEmpty()) {
                // Header lesen
            }
            String[] parts = requestLine.split(" ");
            if (parts.length < 3) {
                sendResponse(output, 400, "text/plain", "Bad Request");
                return;
            }
            String method = parts[0];
            String path = parts[1];
            if (!"GET".equals(method)) {
                sendResponse(output, 405, "text/plain", "Method Not Allowed");
                return;
            }

            if (path.equals("/")) {
                String html = generateHtmlPage(cache);
                sendResponse(output, 200, "text/html", html);
                return;
            }

            if (path.equals("/status")) {
                StringBuilder response = new StringBuilder();
                cache.forEach((id, data) -> {
                    response.append(data.getSensorId())
                            .append(" | ")
                            .append(data.getType())
                            .append(" = ")
                            .append(data.getValue())
                            .append(" ")
                            .append(data.getUnit())
                            .append(" @ ")
                            .append(data.getTimestamp())
                            .append("\n");
                });
                sendResponse(output, 200, "text/plain", response.toString());
            } else if (path.equals("/sensors")) {
                String json = mapper.writeValueAsString(cache.values());
                sendResponse(output, 200, "application/json", json);
            } else if (path.startsWith("/sensor/")) {
                String sensorId = path.substring("/sensor/".length());
                SensorData data = cache.get(sensorId);
                if (data == null) {
                    sendResponse(output, 404, "text/plain", "Sensor not found");
                } else {
                    String json = mapper.writeValueAsString(data);
                    sendResponse(output, 200, "application/json", json);
                }
            } else if (path.equals("/history")) {
                List<SensorData> allHistory = history.values().stream()
                        .flatMap(List::stream)
                        .collect(Collectors.toList());
                String json = mapper.writeValueAsString(allHistory);
                sendResponse(output, 200, "application/json", json);
            } else if (path.startsWith("/history/")) {
                String sensorId = path.substring("/history/".length());
                List<SensorData> list = history.get(sensorId);
                if (list == null) {
                    sendResponse(output, 404, "text/plain", "History not found");
                } else {
                    String json = mapper.writeValueAsString(list);
                    sendResponse(output, 200, "application/json", json);
                }
            } else {
                sendResponse(output, 404, "text/plain", "Not Found");
            }
        } finally {
            client.close();
        }
    }

    private static void sendResponse(
            OutputStream output,
            int statusCode,
            String contentType,
            String body
    ) throws IOException {
        String statusText = switch (statusCode) {
            case 200 -> "OK";
            case 400 -> "Bad Request";
            case 404 -> "Not Found";
            case 405 -> "Method Not Allowed";
            default -> "Internal Server Error";
        };
        byte[] bodyBytes = body.getBytes(StandardCharsets.UTF_8);
        String responseHeader =
                "HTTP/1.1 " + statusCode + " " + statusText + "\r\n" +
                        "Content-Type: " + contentType + "; charset=utf-8\r\n" +
                        "Content-Length: " + bodyBytes.length + "\r\n" +
                        "Connection: close\r\n" +
                        "\r\n";
        output.write(responseHeader.getBytes(StandardCharsets.UTF_8));
        output.write(bodyBytes);
        output.flush();
    }

    private static String generateHtmlPage(ConcurrentHashMap<String, SensorData> cache) {
        StringBuilder html = new StringBuilder();
        html.append("""
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="UTF-8">
            <title>🚗 Connected Cars – CCU MQTT Dashboard</title>
            <style>
                * { margin: 0; padding: 0; box-sizing: border-box; }
                body {
                    font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
                    background: linear-gradient(135deg, #0b1121, #1a2744);
                    color: #e0e6f0;
                    min-height: 100vh;
                    display: flex;
                    justify-content: center;
                    align-items: center;
                    padding: 20px;
                }
                .card {
                    background: rgba(255, 255, 255, 0.05);
                    backdrop-filter: blur(12px);
                    border-radius: 32px;
                    padding: 40px 48px;
                    max-width: 900px;
                    width: 100%;
                    border: 1px solid rgba(255, 255, 255, 0.08);
                    box-shadow: 0 25px 50px -12px rgba(0,0,0,0.8);
                }
                h1 {
                    font-size: 28px;
                    font-weight: 600;
                    margin-bottom: 8px;
                    display: flex;
                    align-items: center;
                    gap: 12px;
                    color: #ffffff;
                }
                .subtitle {
                    color: #8899bb;
                    margin-bottom: 28px;
                    font-size: 15px;
                    border-left: 3px solid #3b82f6;
                    padding-left: 16px;
                }
                .grid {
                    display: grid;
                    grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
                    gap: 16px;
                    margin-top: 12px;
                }
                .sensor-card {
                    background: rgba(255, 255, 255, 0.06);
                    border-radius: 20px;
                    padding: 18px 20px;
                    border-left: 4px solid #3b82f6;
                    transition: 0.25s ease;
                }
                .sensor-card:hover {
                    background: rgba(255, 255, 255, 0.10);
                    transform: translateY(-2px);
                }
                .sensor-name {
                    font-weight: 600;
                    font-size: 16px;
                    color: #ffffff;
                    display: flex;
                    justify-content: space-between;
                    align-items: center;
                }
                .sensor-type {
                    font-size: 12px;
                    background: rgba(255,255,255,0.08);
                    padding: 2px 12px;
                    border-radius: 30px;
                    color: #a0b4d0;
                }
                .sensor-value {
                    font-size: 26px;
                    font-weight: 700;
                    margin: 6px 0 2px;
                    color: #60a5fa;
                }
                .sensor-unit {
                    font-size: 14px;
                    color: #8899bb;
                    font-weight: 400;
                }
                .sensor-time {
                    font-size: 12px;
                    color: #6a7a9a;
                    margin-top: 6px;
                }
                .footer {
                    margin-top: 24px;
                    padding-top: 16px;
                    border-top: 1px solid rgba(255,255,255,0.06);
                    display: flex;
                    justify-content: space-between;
                    font-size: 13px;
                    color: #667a9a;
                    flex-wrap: wrap;
                    gap: 8px;
                }
                .badge {
                    background: rgba(59, 130, 246, 0.2);
                    color: #60a5fa;
                    padding: 4px 16px;
                    border-radius: 30px;
                    font-size: 12px;
                    border: 1px solid rgba(59, 130, 246, 0.15);
                }
                .empty {
                    color: #667a9a;
                    padding: 30px 0;
                    text-align: center;
                    font-style: italic;
                }
            </style>
        </head>
        <body>
            <div class="card">
                <h1>🚗 Connected Cars (MQTT + gRPC)</h1>
                <div class="subtitle">Zentrale Steuereinheit (CCU) – Live-Daten über MQTT</div>
        """);

        if (cache.isEmpty()) {
            html.append("""
                <div class="empty">⏳ Warte auf Sensordaten …</div>
        """);
        } else {
            html.append("<div class='grid'>");
            for (SensorData data : cache.values()) {
                String color = switch (data.getType()) {
                    case "Tank" -> "#22c55e";
                    case "Speed" -> "#facc15";
                    case "Odometer" -> "#8b5cf6";
                    case "Traffic" -> "#f97316";
                    default -> "#60a5fa";
                };
                html.append("""
                    <div class="sensor-card" style="border-left-color: %s;">
                        <div class="sensor-name">
                            <span>%s</span>
                            <span class="sensor-type">%s</span>
                        </div>
                        <div class="sensor-value">%.1f <span class="sensor-unit">%s</span></div>
                        <div class="sensor-time">🕒 %s</div>
                    </div>
                """.formatted(color, data.getSensorId(), data.getType(), data.getValue(), data.getUnit(), data.getTimestamp()));
            }
            html.append("</div>");
        }

        html.append("""
                <div class="footer">
                    <span>📡 Live-Daten über MQTT · Aktualisierung alle 2 Sekunden</span>
                    <span class="badge">⚡ %d Sensoren aktiv</span>
                </div>
            </div>
        </body>
        </html>
        """.formatted(cache.size()));

        return html.toString();
    }
}