package sensor;

import common.SensorData;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;

public class UDPSender {

    private final DatagramSocket socket;
    private final InetAddress address;
    private final int port;
    private final ObjectMapper mapper;

    public UDPSender(String host, int port) throws Exception {
        this.socket = new DatagramSocket();
        this.address = InetAddress.getByName(host);
        this.port = port;

        this.mapper = new ObjectMapper();
        this.mapper.findAndRegisterModules();
        this.mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public void send(SensorData data) throws Exception {
        String json = mapper.writeValueAsString(data);
        byte[] buffer = json.getBytes(StandardCharsets.UTF_8);

        DatagramPacket packet = new DatagramPacket(
                buffer,
                buffer.length,
                address,
                port
        );

        socket.send(packet);
        System.out.println("Sent: " + json);
    }

    public void close() {
        socket.close();
    }
}