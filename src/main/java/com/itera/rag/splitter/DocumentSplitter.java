package com.itera.rag.splitter;

import org.springframework.ai.document.Document;

import java.util.List;

/**
 * Strategy interface for splitting raw text into chunks suitable for embedding and retrieval.
 * Implementations are auto-discovered as Spring beans and listed via GET /api/splitters.
 */
public interface DocumentSplitter {

    List<Document> split(String text, SplitOptions options);

    default String getName() {
        return getClass().getSimpleName();
    }

    default String getDescription() {
        return "Document splitter";
    }
}
