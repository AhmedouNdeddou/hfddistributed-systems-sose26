package rpc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import common.SensorData;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class SensorStorage {
    private static final String STORAGE_FILE =
            System.getProperty("user.dir") + File.separator + "data" + File.separator + "sensor_history.json";
    private final List<SensorData> dataList = new CopyOnWriteArrayList<>();
    private final ObjectMapper mapper;

    public SensorStorage() {
        this.mapper = new ObjectMapper();
        this.mapper.registerModule(new JavaTimeModule());
        this.mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        loadExistingData();
    }

    public void save(List<SensorData> newData) throws IOException {
        dataList.addAll(newData);
        mapper.writeValue(new File(STORAGE_FILE), dataList);
    }

    public List<SensorData> loadExistingData() {
        try {
            File file = new File(STORAGE_FILE);
            if (file.exists()) {
                return mapper.readValue(file,
                        mapper.getTypeFactory().constructCollectionType(List.class, SensorData.class));
            }
        } catch (IOException e) {
            // Keine vorhandenen Daten – wird ignoriert
        }
        return new ArrayList<>();
    }

    public List<SensorData> getAllData() {
        return new ArrayList<>(dataList);
    }
}