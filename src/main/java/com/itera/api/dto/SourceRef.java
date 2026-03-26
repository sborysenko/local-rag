package com.itera.api.dto;

public record SourceRef(
        String documentId,
        String documentName,
        String chunkName,
        String excerpt
) {}
