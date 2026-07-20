package mqtt;

import org.eclipse.paho.client.mqttv3.*;
import org.junit.jupiter.api.Test;

public class MQTTPublishPerformanceTest {

    @Test
    void testPublishPerformance() throws MqttException {
        String broker = "tcp://localhost:1883";
        MqttClient client = new MqttClient(broker, "perf-test");
        MqttConnectOptions options = new MqttConnectOptions();
        options.setCleanSession(true);
        client.connect(options);

        int messages = 100;
        long start = System.currentTimeMillis();

        for (int i = 0; i < messages; i++) {
            MqttMessage msg = new MqttMessage(("{\"value\":" + i + "}").getBytes());
            msg.setQos(1);
            client.publish("perf/topic", msg);
        }

        long duration = System.currentTimeMillis() - start;
        System.out.println("MQTT Performance: " + messages + " Nachrichten in " + duration + " ms");
        System.out.println("Durchsatz: " + (messages * 1000.0 / duration) + " msg/s");

        client.disconnect();
        client.close();
    }
}