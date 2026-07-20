package common;

import java.time.LocalDateTime;

public class SensorData {
    private String sensorId;
    private String type;
    private double value;
    private String unit;
    private LocalDateTime timestamp;

    // Wichtig für Jackson:
    // Jackson braucht einen leeren Konstruktor,
    // damit JSON wieder in ein SensorData-Objekt umgewandelt werden kann.
    public SensorData() {
    }

    public SensorData(String sensorId, String type, double value, String unit) {
        this.sensorId = sensorId;
        this.type = type;
        this.value = value;
        this.unit = unit;
        this.timestamp = LocalDateTime.now();
    }

    public String getSensorId() {
        return sensorId;
    }

    public void setSensorId(String sensorId) {
        this.sensorId = sensorId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public double getValue() {
        return value;
    }

    public void setValue(double value) {
        this.value = value;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    @Override
    public String toString() {
        return "SensorData{" +
                "sensorId='" + sensorId + '\'' +
                ", type='" + type + '\'' +
                ", value=" + value +
                ", unit='" + unit + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}