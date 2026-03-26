package com.itera.api.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record DocumentAddRequest(
        @NotBlank(message = "Content must not be blank")
        String content,
        @NotBlank(message = "Name must not be blank")
        String name,
        String splitterName,
        Map<String, Object> metadata
) {}
