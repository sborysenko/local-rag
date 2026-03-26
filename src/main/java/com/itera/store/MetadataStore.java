package com.itera.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itera.config.AppProperties;
import com.itera.model.DbMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.util.*;

@Component
public class MetadataStore {

    private static final Logger log = LoggerFactory.getLogger(MetadataStore.class);

    private final ObjectMapper objectMapper;
    private final String databaseRoot;

    public MetadataStore(ObjectMapper objectMapper, AppProperties props) {
        this.objectMapper = objectMapper;
        this.databaseRoot = props.databaseRoot();
    }

    public void saveMetadata(String dbName, DbMetadata metadata) {
        File file = metadataFile(dbName);
        file.getParentFile().mkdirs();
        try {
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(file, metadata);
        } catch (IOException e) {
            throw new RuntimeException("Failed to save metadata for DB: " + dbName, e);
        }
    }

    public DbMetadata loadMetadata(String dbName) {
        File file = metadataFile(dbName);
        if (!file.exists()) return null;
        try {
            return objectMapper.readValue(file, DbMetadata.class);
        } catch (IOException e) {
            log.error("Failed to load metadata for DB {}: {}", dbName, e.getMessage());
            return null;
        }
    }

    /** Save just text + metadata (not embeddings) for BM25 purposes */
    public void saveDocuments(String dbName, List<Document> documents) {
        File file = documentsFile(dbName);
        file.getParentFile().mkdirs();
        List<Map<String, Object>> entries = documents.stream().map(d -> {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("id", d.getId());
            entry.put("text", d.getText());
            entry.put("metadata", d.getMetadata());
            return entry;
        }).toList();
        try {
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(file, entries);
        } catch (IOException e) {
            log.error("Failed to save documents for DB {}: {}", dbName, e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    public List<Document> loadDocuments(String dbName) {
        File file = documentsFile(dbName);
        if (!file.exists()) return List.of();
        try {
            List<Map<String, Object>> entries = objectMapper.readValue(file, List.class);
            return entries.stream().map(e -> {
                String text = (String) e.get("text");
                Map<String, Object> meta = (Map<String, Object>) e.getOrDefault("metadata", Map.of());
                return new Document(text, meta);
            }).toList();
        } catch (IOException e) {
            log.error("Failed to load documents for DB {}: {}", dbName, e.getMessage());
            return List.of();
        }
    }

    public List<String> listDbs() {
        File root = new File(databaseRoot);
        if (!root.exists()) return List.of();
        File[] dirs = root.listFiles(f -> f.isDirectory() && new File(f, "metadata.json").exists());
        if (dirs == null) return List.of();
        return Arrays.stream(dirs).map(File::getName).sorted().toList();
    }

    public boolean deleteDb(String dbName) {
        File dbDir = new File(databaseRoot, dbName);
        if (!dbDir.exists()) return false;
        return deleteRecursively(dbDir);
    }

    private boolean deleteRecursively(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) deleteRecursively(child);
            }
        }
        return file.delete();
    }

    private File metadataFile(String dbName) {
        return new File(databaseRoot + "/" + dbName + "/metadata.json");
    }

    private File documentsFile(String dbName) {
        return new File(databaseRoot + "/" + dbName + "/documents.json");
    }

    public File storeFile(String dbName) {
        return new File(databaseRoot + "/" + dbName + "/vector-store.json");
    }
}
