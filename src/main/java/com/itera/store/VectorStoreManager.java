package com.itera.store;

import com.itera.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.List;

@Component
public class VectorStoreManager {

    private static final Logger log = LoggerFactory.getLogger(VectorStoreManager.class);

    private final SimpleVectorStore store;
    private final File storeFile;

    public VectorStoreManager(SimpleVectorStore store, AppProperties properties) {
        this.store = store;
        this.storeFile = new File(properties.vectorStore().filePath());
    }

    @EventListener(ApplicationReadyEvent.class)
    public void load() {
        if (storeFile.exists()) {
            log.info("Loading vector store from {}", storeFile.getAbsolutePath());
            store.load(new FileSystemResource(storeFile));
        } else {
            log.info("No existing vector store found at {}, starting fresh", storeFile.getAbsolutePath());
        }
    }

    public void add(List<Document> documents) {
        store.add(documents);
        persist();
    }

    public void delete(List<String> chunkIds) {
        if (!chunkIds.isEmpty()) {
            store.delete(chunkIds);
            persist();
        }
    }

    public List<Document> similaritySearch(SearchRequest request) {
        return store.similaritySearch(request);
    }

    private void persist() {
        File parent = storeFile.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        store.save(storeFile);
        log.debug("Vector store persisted to {}", storeFile.getAbsolutePath());
    }
}
