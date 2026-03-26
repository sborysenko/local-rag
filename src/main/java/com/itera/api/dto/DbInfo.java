package com.itera.api.dto;

import com.itera.model.DbMetadata;

public record DbInfo(String name, DbMetadata meta) {}
