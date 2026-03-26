package com.itera.model;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DbMetadata(
        String retrieverType,       // "Simple" or "Hybrid"
        String embeddingsEngine,    // "HuggingFaceEmbeddings", "OllamaEmbeddings", "OpenAIEmbeddings"
        String embeddingsModel,     // model identifier
        double alpha,               // hybrid blend (0.5 = 50/50 BM25 + dense)
        List<FileEntry> documents
) {
    public DbMetadata {
        if (retrieverType == null) retrieverType = "Simple";
        if (embeddingsEngine == null) embeddingsEngine = "HuggingFaceEmbeddings";
        if (documents == null) documents = List.of();
    }
}
