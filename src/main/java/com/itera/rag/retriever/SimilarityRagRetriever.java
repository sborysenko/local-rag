package com.itera.rag.retriever;

import com.itera.store.VectorStoreManager;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Default retriever using cosine similarity search via SimpleVectorStore.
 * The vector store embeds the query internally using the configured EmbeddingModel.
 */
@Component
public class SimilarityRagRetriever implements RagRetriever {

    private final VectorStoreManager vectorStoreManager;

    public SimilarityRagRetriever(VectorStoreManager vectorStoreManager) {
        this.vectorStoreManager = vectorStoreManager;
    }

    @Override
    public List<Document> retrieve(String query, int topK) {
        return vectorStoreManager.similaritySearch(
                SearchRequest.builder().query(query).topK(topK).build()
        );
    }
}
