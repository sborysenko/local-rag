package com.itera.api.dto;

import java.util.Map;

public record ChunkInfo(
        int index,
        String content,
        int length,
        Map<String, Object> metadata
) {}
