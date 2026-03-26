package com.itera.rag.splitter;

import org.springframework.ai.document.Document;

import java.util.List;

public interface DocumentSplitter {
    String getName();
    List<Document> split(String text, String documentName, int chunkSize);
}
