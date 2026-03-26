package com.itera.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itera.api.dto.DocumentInfo;
import com.itera.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class DocumentRegistry {

    private static final Logger log = LoggerFactory.getLogger(DocumentRegistry.class);

    private final Map<String, DocumentInfo> registry = new ConcurrentHashMap<>();
    private final File registryFile;
    private final ObjectMapper objectMapper;

    public DocumentRegistry(AppProperties properties, ObjectMapper objectMapper) {
        this.registryFile = new File(properties.documentRegistry().filePath());
        this.objectMapper = objectMapper;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void load() {
        if (!registryFile.exists()) {
            log.info("No document registry found at {}, starting fresh", registryFile.getAbsolutePath());
            return;
        }
        try {
            DocumentInfo[] infos = objectMapper.readValue(registryFile, DocumentInfo[].class);
            for (DocumentInfo info : infos) {
                registry.put(info.id(), info);
            }
            log.info("Loaded {} documents from registry", registry.size());
        } catch (Exception e) {
            log.error("Failed to load document registry", e);
        }
    }

    public void register(DocumentInfo info) {
        registry.put(info.id(), info);
        persist();
    }

    public void remove(String id) {
        registry.remove(id);
        persist();
    }

    public Optional<DocumentInfo> findById(String id) {
        return Optional.ofNullable(registry.get(id));
    }

    public List<DocumentInfo> findAll() {
        return List.copyOf(registry.values());
    }

    public int count() {
        return registry.size();
    }

    public int totalChunkCount() {
        return registry.values().stream().mapToInt(DocumentInfo::chunkCount).sum();
    }

    private void persist() {
        try {
            File parent = registryFile.getParentFile();
            if (parent != null) {
                parent.mkdirs();
            }
            Collection<DocumentInfo> values = registry.values();
            objectMapper.writeValue(registryFile, values);
        } catch (Exception e) {
            log.error("Failed to persist document registry", e);
        }
    }
}
