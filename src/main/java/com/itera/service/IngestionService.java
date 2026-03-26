package com.itera.service;

import com.itera.model.DbMetadata;
import com.itera.model.FileEntry;
import com.itera.rag.splitter.ArticleDocumentSplitter;
import com.itera.rag.splitter.DocumentSplitter;
import com.itera.rag.splitter.NumberingDocumentSplitter;
import com.itera.rag.splitter.RecursiveDocumentSplitter;
import com.itera.store.MetadataStore;
import com.itera.store.VectorStoreManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class IngestionService {

    private static final Logger log = LoggerFactory.getLogger(IngestionService.class);

    private final Map<String, DocumentSplitter> splitters;
    private final VectorStoreManager vectorStoreManager;
    private final MetadataStore metadataStore;

    public IngestionService(
            RecursiveDocumentSplitter recursiveSplitter,
            ArticleDocumentSplitter articleSplitter,
            NumberingDocumentSplitter numberingSplitter,
            VectorStoreManager vectorStoreManager,
            MetadataStore metadataStore) {
        this.splitters = Map.of(
                "Recursive", recursiveSplitter,
                "Article split", articleSplitter,
                "Numbering split", numberingSplitter
        );
        this.vectorStoreManager = vectorStoreManager;
        this.metadataStore = metadataStore;
    }

    /** Create a new vector DB from uploaded files */
    public String createDb(String dbName, String engine, String model, String mode,
                           List<MultipartFile> files, List<FileIngestionConfig> fileConfigs) {
        // Create vector store
        vectorStoreManager.createStore(dbName, engine, model);

        List<FileEntry> fileEntries = new ArrayList<>();

        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);
            FileIngestionConfig cfg = i < fileConfigs.size() ? fileConfigs.get(i) : defaultConfig(file);

            String text = readFile(file);
            String docName = cfg.documentName() != null ? cfg.documentName() : file.getOriginalFilename();
            int chunkSize = parseChunkSize(cfg.chunkSize(), 1000);
            DocumentSplitter splitter = resolveSplitter(cfg.chunker());

            List<Document> chunks = splitter.split(text, docName, chunkSize);
            vectorStoreManager.addDocuments(dbName, chunks);

            log.info("Ingested '{}' -> {} chunks via {}", docName, chunks.size(), splitter.getName());
            fileEntries.add(new FileEntry(file.getOriginalFilename(), docName, splitter.getName(), String.valueOf(chunkSize)));
        }

        // Save DB metadata
        DbMetadata meta = new DbMetadata(mode, engine, model, 0.5, fileEntries);
        metadataStore.saveMetadata(dbName, meta);

        return dbName;
    }

    /** Preview chunks without persisting */
    public List<Document> previewChunks(MultipartFile file, FileIngestionConfig cfg) {
        String text = readFile(file);
        String docName = cfg.documentName() != null ? cfg.documentName() : file.getOriginalFilename();
        int chunkSize = parseChunkSize(cfg.chunkSize(), 1000);
        DocumentSplitter splitter = resolveSplitter(cfg.chunker());
        return splitter.split(text, docName, chunkSize);
    }

    private DocumentSplitter resolveSplitter(String name) {
        DocumentSplitter splitter = splitters.get(name);
        return splitter != null ? splitter : splitters.get("Recursive");
    }

    private String readFile(MultipartFile file) {
        try {
            return new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read file: " + file.getOriginalFilename(), e);
        }
    }

    private int parseChunkSize(String value, int defaultVal) {
        if (value == null || value.isBlank()) return defaultVal;
        try { return Integer.parseInt(value); } catch (NumberFormatException e) { return defaultVal; }
    }

    private FileIngestionConfig defaultConfig(MultipartFile file) {
        return new FileIngestionConfig(file.getOriginalFilename(), file.getOriginalFilename(), "Recursive", "1000");
    }

    public record FileIngestionConfig(String fileName, String documentName, String chunker, String chunkSize) {}
}
