package com.itera.rag.retriever;

import com.itera.store.VectorStoreManager;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.stereotype.Component;

import java.util.List;

@Component("simpleRetriever")
public class SimpleRetriever implements RagRetriever {

    private final VectorStoreManager vectorStoreManager;

    public SimpleRetriever(VectorStoreManager vectorStoreManager) {
        this.vectorStoreManager = vectorStoreManager;
    }

    @Override
    public List<RetrievedChunk> retrieve(String query, int topK, double threshold, String dbName) {
        List<Document> docs = vectorStoreManager.getStore(dbName)
                .similaritySearch(SearchRequest.builder()
                        .query(query)
                        .topK(topK)
                        .similarityThreshold(threshold)
                        .build());
        return docs.stream()
                .map(d -> new RetrievedChunk(d.getId(), d.getText(), d.getMetadata(), 1.0))
                .toList();
    }
}
