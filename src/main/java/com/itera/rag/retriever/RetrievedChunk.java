package com.itera.rag.retriever;

import java.util.Map;

public record RetrievedChunk(
        String id,
        String text,
        Map<String, Object> metadata,
        double score
) {
    public String documentName() {
        Object v = metadata.get("document");
        return v != null ? v.toString() : "";
    }

    public String articleStr() {
        Object v = metadata.get("article");
        return v != null ? v.toString() : "";
    }

    public String format() {
        String doc = documentName();
        String art = articleStr();
        StringBuilder sb = new StringBuilder();
        if (!doc.isEmpty()) sb.append("Document: ").append(doc);
        if (!art.isEmpty()) sb.append(", Article: ").append(art);
        if (!sb.isEmpty()) sb.append("\n");
        sb.append(text);
        return sb.toString();
    }
}
