package com.itera.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record SplitPreviewRequest(
        @NotBlank(message = "Text must not be blank")
        String text,
        String splitterName,
        @Min(value = 50, message = "Chunk size must be at least 50")
        int chunkSize,
        @Min(value = 0, message = "Chunk overlap must be non-negative")
        int chunkOverlap
) {}
