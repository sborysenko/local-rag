package com.itera.api.dto;

import java.time.Instant;
import java.util.List;

/**
 * Represents a logical document (collection of chunks) stored in the RAG system.
 * chunkIds are stored for deletion support and exposed in the API for transparency.
 */
public record DocumentInfo(
        String id,
        String name,
        String embeddingModel,
        int chunkCount,
        List<String> chunkIds,
        Instant createdAt
) {}
