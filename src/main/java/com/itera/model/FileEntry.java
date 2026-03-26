package com.itera.model;

public record FileEntry(
        String fileName,
        String documentName,
        String chunker,
        String chunkSize
) {}
