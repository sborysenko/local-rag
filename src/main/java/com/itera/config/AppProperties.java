package com.itera.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("rag")
public record AppProperties(
        VectorStore vectorStore,
        DocumentRegistry documentRegistry,
        Splitter splitter,
        Retriever retriever
) {
    public record VectorStore(String filePath) {}
    public record DocumentRegistry(String filePath) {}
    public record Splitter(int chunkSize, int chunkOverlap) {}
    public record Retriever(int topK) {}
}
