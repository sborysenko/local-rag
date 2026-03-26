package com.itera.store;

import com.itera.model.DbMetadata;
import com.itera.rag.embedding.EmbeddingProviderFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class VectorStoreManager {

    private static final Logger log = LoggerFactory.getLogger(VectorStoreManager.class);

    private final Map<String, SimpleVectorStore> stores = new ConcurrentHashMap<>();
    private final Map<String, List<Document>> docCache = new ConcurrentHashMap<>();

    private final MetadataStore metadataStore;
    private final EmbeddingProviderFactory embeddingFactory;

    public VectorStoreManager(MetadataStore metadataStore, EmbeddingProviderFactory embeddingFactory) {
        this.metadataStore = metadataStore;
        this.embeddingFactory = embeddingFactory;
    }

    /** Create a new (empty) vector store for a DB */
    public SimpleVectorStore createStore(String dbName, String engine, String model) {
        EmbeddingModel em = embeddingFactory.createEmbedding(engine, model);
        SimpleVectorStore store = SimpleVectorStore.builder(em).build();
        stores.put(dbName, store);
        docCache.put(dbName, new ArrayList<>());
        return store;
    }

    /** Get or lazy-load a vector store for an existing DB */
    public SimpleVectorStore getStore(String dbName) {
        return stores.computeIfAbsent(dbName, this::loadStore);
    }

    /** Add documents to a DB and persist */
    public void addDocuments(String dbName, List<Document> documents) {
        SimpleVectorStore store = getStore(dbName);
        store.add(documents);
        docCache.computeIfAbsent(dbName, k -> new ArrayList<>()).addAll(documents);
        persist(dbName);
        metadataStore.saveDocuments(dbName, docCache.get(dbName));
        log.info("Added {} documents to DB '{}'", documents.size(), dbName);
    }

    /** Get all raw documents for a DB (used by HybridRetriever for BM25) */
    public List<Document> getAllDocuments(String dbName) {
        return docCache.computeIfAbsent(dbName, k -> new ArrayList<>(metadataStore.loadDocuments(k)));
    }

    /** Evict a DB from cache (e.g., after deletion) */
    public void evict(String dbName) {
        stores.remove(dbName);
        docCache.remove(dbName);
    }

    private SimpleVectorStore loadStore(String dbName) {
        DbMetadata meta = metadataStore.loadMetadata(dbName);
        if (meta == null) {
            throw new IllegalArgumentException("Vector DB not found: " + dbName);
        }
        EmbeddingModel em = embeddingFactory.createEmbedding(meta.embeddingsEngine(), meta.embeddingsModel());
        SimpleVectorStore store = SimpleVectorStore.builder(em).build();
        File storeFile = metadataStore.storeFile(dbName);
        if (storeFile.exists()) {
            log.info("Loading vector store for DB '{}' from {}", dbName, storeFile);
            store.load(new FileSystemResource(storeFile));
        }
        // Also warm up doc cache
        docCache.computeIfAbsent(dbName, k -> new ArrayList<>(metadataStore.loadDocuments(k)));
        return store;
    }

    private void persist(String dbName) {
        SimpleVectorStore store = stores.get(dbName);
        if (store == null) return;
        File storeFile = metadataStore.storeFile(dbName);
        storeFile.getParentFile().mkdirs();
        store.save(storeFile);
        log.debug("Persisted vector store for DB '{}'", dbName);
    }
}
