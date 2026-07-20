package sensor;

import common.SensorData;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.eclipse.paho.client.mqttv3.*;

        import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MQTTSensor {
    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: MQTTSensor <sensorId> <type>");
            System.exit(1);
        }

        String sensorId = args[0];
        String type = args[1];
        Logger logger = Logger.getLogger(MQTTSensor.class.getName());

        String broker = System.getenv().getOrDefault("MQTT_BROKER", "tcp://localhost:1883");
        String clientId = "sensor-" + sensorId + "-" + System.currentTimeMillis();

        MqttClient client = new MqttClient(broker, clientId);
        MqttConnectOptions options = new MqttConnectOptions();
        options.setCleanSession(true);
        client.connect(options);
        logger.info("Connected to MQTT broker: " + broker);

        ObjectMapper mapper = new ObjectMapper();
        mapper.findAndRegisterModules();
        mapper.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        double[] tank = {100.0};
        double[] odometer = {0.0};

        Executors.newSingleThreadScheduledExecutor().scheduleAtFixedRate(() -> {
            try {
                double value; String unit;
                switch (type) {
                    case "Tank": tank[0] = Math.max(0, tank[0] - Math.random() * 2); value = tank[0]; unit = "percent"; break;
                    case "Speed": value = 30 + Math.random() * 100; unit = "km/h"; break;
                    case "Odometer": odometer[0] += 0.5 + Math.random() * 1.5; value = odometer[0]; unit = "km"; break;
                    case "Traffic": value = (int)(Math.random() * 4); unit = "level"; break;
                    default: throw new IllegalArgumentException("Unknown type: " + type);
                }

                SensorData data = new SensorData(sensorId, type, value, unit);
                String json = mapper.writeValueAsString(data);
                MqttMessage message = new MqttMessage(json.getBytes());
                message.setQos(1);
                client.publish("sensors/" + type.toLowerCase(), message);
                System.out.println("Published: " + json + " on sensors/" + type.toLowerCase());

            } catch (Exception e) {
                logger.log(Level.SEVERE, "Send error", e);
            }
        }, 0, 2, TimeUnit.SECONDS);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try { client.disconnect(); client.close(); } catch (MqttException e) {}
        }));

        Thread.currentThread().join();
    }
}
