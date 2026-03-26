package com.itera.rag.splitter;

import com.itera.rag.embedding.EmbeddingProvider;
import org.springframework.ai.document.Document;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Default splitter: divides text into fixed-size character windows with configurable overlap.
 * Simple and predictable — good baseline for most document types.
 */
@Component("fixedSizeDocumentSplitter")
@Primary
public class FixedSizeDocumentSplitter implements DocumentSplitter {

    private final EmbeddingProvider embeddingProvider;

    public FixedSizeDocumentSplitter(EmbeddingProvider embeddingProvider) {
        this.embeddingProvider = embeddingProvider;
    }

    @Override
    public String getName() {
        return "Fixed Size";
    }

    @Override
    public String getDescription() {
        return "Splits text into fixed-size character windows with configurable overlap";
    }

    @Override
    public List<Document> split(String text, SplitOptions options) {
        List<Document> chunks = new ArrayList<>();
        int chunkSize = options.chunkSize();
        int overlap = Math.min(options.chunkOverlap(), chunkSize - 1);
        int start = 0;
        int index = 0;
        int length = text.length();

        while (start < length) {
            int end = Math.min(start + chunkSize, length);
            String content = text.substring(start, end);
            chunks.add(new Document(content, buildMetadata(index, options, "fixed-size")));
            start += (chunkSize - overlap);
            index++;
        }
        return chunks;
    }

    private Map<String, Object> buildMetadata(int index, SplitOptions options, String sourceType) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("documentId", options.documentId());
        metadata.put("documentName", options.documentName());
        metadata.put("chunkIndex", index);
        metadata.put("chunkName", options.documentName() + "_chunk_" + index);
        metadata.put("embeddingModel", embeddingProvider.getModelName());
        metadata.put("sourceType", sourceType);
        metadata.put("chunkSize", options.chunkSize());
        if (options.extraMetadata() != null) {
            metadata.putAll(options.extraMetadata());
        }
        return metadata;
    }
}
