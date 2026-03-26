package com.itera.api.dto;

public record RagStatusResponse(
        int documentCount,
        int chunkCount,
        String embeddingModel
) {}
