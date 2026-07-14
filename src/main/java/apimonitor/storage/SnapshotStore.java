package apimonitor.storage;

import apimonitor.core.ApiEndpoint;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class SnapshotStore {

    private static final ObjectMapper mapper = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    private final Path storageDir;

    public SnapshotStore(String storageDir) {
        this.storageDir = Paths.get(storageDir);
        try {
            Files.createDirectories(this.storageDir);
        } catch (IOException e) {
            throw new RuntimeException("Could not create storage dir: " + storageDir, e);
        }
    }

    public void save(String baseUrl, List<ApiEndpoint> endpoints) {
        try {
            File file = getFile(baseUrl);
            mapper.writeValue(file, endpoints);
        } catch (IOException e) {
            throw new RuntimeException("Failed to save snapshot for " + baseUrl, e);
        }
    }

    public List<ApiEndpoint> load(String baseUrl) {
        File file = getFile(baseUrl);
        if (!file.exists()) return new ArrayList<>();

        try {
            return mapper.readValue(file, mapper.getTypeFactory().constructCollectionType(List.class, ApiEndpoint.class));
        } catch (IOException e) {
            throw new RuntimeException("Failed to load snapshot for " + baseUrl, e);
        }
    }

    private File getFile(String baseUrl) {
        String filename = baseUrl.replaceAll("https?://", "").replaceAll("/", "_").replaceAll(":", "_") + ".json";
        return storageDir.resolve(filename).toFile();
    }
}