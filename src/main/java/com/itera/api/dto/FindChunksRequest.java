package com.itera.api.dto;

import java.util.List;

public record FindChunksRequest(
        List<String> dbNames,
        String query,
        String chunkingModel,
        int topK,
        double threshold
) {}
