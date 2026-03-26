package com.itera.api.dto;

import java.util.List;

public record ChatResponse(
        String answer,
        List<SourceRef> sources
) {}
