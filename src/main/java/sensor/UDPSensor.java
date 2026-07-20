package sensor;

import common.SensorData;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

// ======================================================
// AUFGABE 1: Sensor-Simulation
//
// Diese Klasse simuliert einen Sensor.
// Sie erzeugt regelmäßig neue SensorData-Objekte
// und übergibt sie an UDPSender.
// ======================================================
public class UDPSensor {

    public static void main(String[] args) throws Exception {

        // ======================================================
        // AUFGABE 1: Startargumente prüfen
        // ======================================================
        if (args.length < 2) {
            System.err.println("Usage: UDPSensor <sensorId> <type>");
            System.err.println("Type: Tank, Odometer, Traffic, Speed");
            System.exit(1);
        }

        String sensorId = args[0];
        String type = args[1];

        Logger logger = Logger.getLogger(UDPSensor.class.getName());

        // ======================================================
        // AUFGABE 1: Ziel der CCU
        // In Docker ist "ccu-receiver" der Service-Name.
        // ======================================================
        String host = System.getenv().getOrDefault("CCU_HOST", "localhost");
        int port = Integer.parseInt(System.getenv().getOrDefault("CCU_PORT", "5005"));

        UDPSender sender = new UDPSender(host, port);

        // ======================================================
        // AUFGABE 1: Simulationszustände
        // ======================================================
        double[] odometer = {0.0};
        double[] tank = {100.0};

        ScheduledExecutorService executor = Executors.newScheduledThreadPool(1);

        executor.scheduleAtFixedRate(() -> {
            try {
                double value;
                String unit;

                // ======================================================
                // AUFGABE 1: Werte abhängig vom Sensortyp erzeugen
                // ======================================================
                switch (type) {
                    case "Tank":
                        tank[0] = Math.max(0, tank[0] - Math.random() * 0.2);
                        value = tank[0];
                        unit = "percent";
                        break;

                    case "Odometer":
                        odometer[0] += 0.5 + Math.random() * 1.5;
                        value = odometer[0];
                        unit = "km";
                        break;

                    case "Traffic":
                        value = (int) (Math.random() * 4);
                        unit = "level";
                        break;

                    case "Speed":
                        value = 30 + Math.random() * 100;
                        unit = "km/h";
                        break;

                    default:
                        throw new IllegalArgumentException("Unknown sensor type: " + type);
                }

                SensorData data = new SensorData(sensorId, type, value, unit);

                // Sensordaten per UDP senden
                sender.send(data);

            } catch (Exception e) {
                logger.log(Level.SEVERE, "Error in UDP sensor", e);
            }

        }, 0, 2, TimeUnit.SECONDS);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            executor.shutdown();
            sender.close();
        }));

        Thread.currentThread().join();
    }
}