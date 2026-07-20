package common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

class SensorDataTest {

    @Test
    void testConstructorAndGetters() {
        SensorData data = new SensorData("Tank", "Tank", 75.5, "percent");
        assertEquals("Tank", data.getSensorId());
        assertEquals("Tank", data.getType());
        assertEquals(75.5, data.getValue());
        assertEquals("percent", data.getUnit());
        assertNotNull(data.getTimestamp());
    }

    @Test
    void testJsonSerialization() throws Exception {
        ObjectMapper mapper = new ObjectMapper()
                .findAndRegisterModules()
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        SensorData original = new SensorData("Speed", "Speed", 85.3, "km/h");
        String json = mapper.writeValueAsString(original);

        assertTrue(json.contains("Speed"));
        assertTrue(json.contains("85.3"));

        SensorData deserialized = mapper.readValue(json, SensorData.class);
        assertEquals(original.getSensorId(), deserialized.getSensorId());
        assertEquals(original.getValue(), deserialized.getValue());
    }
}