package com.itera.rag.retriever;

import com.itera.store.VectorStoreManager;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.stereotype.Component;

import java.util.*;

@Component("hybridRetriever")
public class HybridRetriever implements RagRetriever {

    private final VectorStoreManager vectorStoreManager;

    public HybridRetriever(VectorStoreManager vectorStoreManager) {
        this.vectorStoreManager = vectorStoreManager;
    }

    @Override
    public List<RetrievedChunk> retrieve(String query, int topK, double threshold, String dbName) {
        return retrieve(query, topK, threshold, dbName, 0.5);
    }

    public List<RetrievedChunk> retrieve(String query, int topK, double threshold, String dbName, double alpha) {
        List<Document> allDocs = vectorStoreManager.getAllDocuments(dbName);
        if (allDocs.isEmpty()) {
            return List.of();
        }

        // BM25 scores
        List<String> texts = allDocs.stream().map(Document::getText).toList();
        Bm25 bm25 = new Bm25(texts);
        double[] bm25Scores = bm25.score(query);

        // Dense scores via vector store (get all docs with low threshold)
        int bigK = Math.min(allDocs.size(), 1000);
        List<Document> denseResults = vectorStoreManager.getStore(dbName)
                .similaritySearch(SearchRequest.builder()
                        .query(query)
                        .topK(bigK)
                        .similarityThreshold(0.0)
                        .build());

        // Map dense results by ID with rank-based normalized scores
        Map<String, Double> denseScoreMap = new HashMap<>();
        for (int i = 0; i < denseResults.size(); i++) {
            double score = 1.0 - (double) i / denseResults.size();
            denseScoreMap.put(denseResults.get(i).getId(), score);
        }

        // Normalize BM25 scores
        double bm25Max = Arrays.stream(bm25Scores).max().orElse(1.0);
        double bm25Min = Arrays.stream(bm25Scores).min().orElse(0.0);

        // Combine scores
        List<RetrievedChunk> candidates = new ArrayList<>();
        for (int i = 0; i < allDocs.size(); i++) {
            Document doc = allDocs.get(i);
            double bm25Norm = bm25Max > bm25Min
                    ? (bm25Scores[i] - bm25Min) / (bm25Max - bm25Min)
                    : 0.0;
            double denseNorm = denseScoreMap.getOrDefault(doc.getId(), 0.0);
            double combined = alpha * bm25Norm + (1 - alpha) * denseNorm;
            if (combined >= threshold) {
                candidates.add(new RetrievedChunk(doc.getId(), doc.getText(), doc.getMetadata(), combined));
            }
        }

        return candidates.stream()
                .sorted(Comparator.comparingDouble(RetrievedChunk::score).reversed())
                .limit(topK)
                .toList();
    }
}
