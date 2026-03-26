package com.itera.service;

import com.itera.api.dto.RagStatusResponse;
import com.itera.config.AppProperties;
import com.itera.rag.embedding.EmbeddingProvider;
import com.itera.rag.retriever.RagRetriever;
import com.itera.store.DocumentRegistry;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RagService {

    private final RagRetriever ragRetriever;
    private final EmbeddingProvider embeddingProvider;
    private final DocumentRegistry documentRegistry;
    private final AppProperties appProperties;

    public RagService(
            RagRetriever ragRetriever,
            EmbeddingProvider embeddingProvider,
            DocumentRegistry documentRegistry,
            AppProperties appProperties) {
        this.ragRetriever = ragRetriever;
        this.embeddingProvider = embeddingProvider;
        this.documentRegistry = documentRegistry;
        this.appProperties = appProperties;
    }

    public List<Document> retrieveContext(String query) {
        return ragRetriever.retrieve(query, appProperties.retriever().topK());
    }

    public String getEmbeddingModelName() {
        return embeddingProvider.getModelName();
    }

    public RagStatusResponse getStatus() {
        return new RagStatusResponse(
                documentRegistry.count(),
                documentRegistry.totalChunkCount(),
                embeddingProvider.getModelName()
        );
    }
}
