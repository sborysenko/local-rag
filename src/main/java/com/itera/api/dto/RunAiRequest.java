package com.itera.api.dto;

import java.util.List;

public record RunAiRequest(
        List<String> dbNames,
        String query,
        String promptModel,
        String llmModel,
        int topK,
        double threshold
) {}
