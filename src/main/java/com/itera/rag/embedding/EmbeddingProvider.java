package com.itera.rag.embedding;

/**
 * Strategy interface for computing text embeddings.
 * The getModelName() result is stored in chunk metadata and used to ensure
 * the same model is used for both stored chunks and query embeddings.
 */
public interface EmbeddingProvider {

    float[] embed(String text);

    String getModelName();
}
