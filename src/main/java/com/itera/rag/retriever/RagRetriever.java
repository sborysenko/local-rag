package com.itera.rag.retriever;

import java.util.List;

public interface RagRetriever {
    List<RetrievedChunk> retrieve(String query, int topK, double threshold, String dbName);
}
