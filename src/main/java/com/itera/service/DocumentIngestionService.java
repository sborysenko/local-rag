package com.itera.service;

import com.itera.api.dto.DocumentInfo;
import com.itera.config.AppProperties;
import com.itera.exception.DocumentIngestionException;
import com.itera.rag.embedding.EmbeddingProvider;
import com.itera.rag.splitter.DocumentSplitter;
import com.itera.rag.splitter.SplitOptions;
import com.itera.store.DocumentRegistry;
import com.itera.store.VectorStoreManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DocumentIngestionService {

    private static final Logger log = LoggerFactory.getLogger(DocumentIngestionService.class);

    private final Map<String, DocumentSplitter> allSplitters;
    private final DocumentSplitter defaultSplitter;
    private final VectorStoreManager vectorStoreManager;
    private final DocumentRegistry documentRegistry;
    private final EmbeddingProvider embeddingProvider;
    private final AppProperties appProperties;

    public DocumentIngestionService(
            Map<String, DocumentSplitter> allSplitters,
            @Qualifier("fixedSizeDocumentSplitter") DocumentSplitter defaultSplitter,
            VectorStoreManager vectorStoreManager,
            DocumentRegistry documentRegistry,
            EmbeddingProvider embeddingProvider,
            AppProperties appProperties) {
        this.allSplitters = allSplitters;
        this.defaultSplitter = defaultSplitter;
        this.vectorStoreManager = vectorStoreManager;
        this.documentRegistry = documentRegistry;
        this.embeddingProvider = embeddingProvider;
        this.appProperties = appProperties;
    }

    public DocumentInfo ingest(String content, String name, String splitterName, Map<String, Object> extraMetadata) {
        String documentId = UUID.randomUUID().toString();
        DocumentSplitter splitter = resolveSplitter(splitterName);
        SplitOptions options = new SplitOptions(
                appProperties.splitter().chunkSize(),
                appProperties.splitter().chunkOverlap(),
                documentId,
                name,
                extraMetadata
        );

        List<Document> chunks = splitter.split(content, options);
        if (chunks.isEmpty()) {
            throw new DocumentIngestionException("Document produced no chunks: " + name);
        }

        List<String> chunkIds = chunks.stream().map(Document::getId).toList();
        vectorStoreManager.add(chunks);
        log.info("Ingested '{}' → {} chunks via {}", name, chunks.size(), splitter.getName());

        DocumentInfo info = new DocumentInfo(
                documentId,
                name,
                embeddingProvider.getModelName(),
                chunks.size(),
                chunkIds,
                Instant.now()
        );
        documentRegistry.register(info);
        return info;
    }

    public DocumentInfo ingestFile(MultipartFile file, String splitterName) {
        String name = file.getOriginalFilename() != null ? file.getOriginalFilename() : "unknown";
        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            return ingest(content, name, splitterName, Map.of());
        } catch (IOException e) {
            throw new DocumentIngestionException("Failed to read uploaded file: " + name, e);
        }
    }

    private DocumentSplitter resolveSplitter(String splitterName) {
        if (splitterName == null || splitterName.isBlank()) {
            return defaultSplitter;
        }
        DocumentSplitter found = allSplitters.get(splitterName);
        if (found == null) {
            log.warn("Splitter '{}' not found, using default", splitterName);
            return defaultSplitter;
        }
        return found;
    }
}
