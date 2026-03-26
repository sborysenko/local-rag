package com.itera.rag.retriever;

import org.springframework.ai.document.Document;

import java.util.List;

/**
 * Strategy interface for retrieving relevant documents from the vector store.
 * The default implementation uses cosine similarity; alternatives could add
 * keyword boosting, MMR re-ranking, etc.
 */
public interface RagRetriever {

    List<Document> retrieve(String query, int topK);
}
