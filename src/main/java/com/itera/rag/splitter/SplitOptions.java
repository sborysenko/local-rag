package com.itera.rag.splitter;

import java.util.Map;

public record SplitOptions(
        int chunkSize,
        int chunkOverlap,
        String documentId,
        String documentName,
        Map<String, Object> extraMetadata
) {}
