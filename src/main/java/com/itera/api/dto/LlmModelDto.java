package com.itera.api.dto;

public record LlmModelDto(
        String code,
        String modelName,
        String inferenceProvider
) {}
