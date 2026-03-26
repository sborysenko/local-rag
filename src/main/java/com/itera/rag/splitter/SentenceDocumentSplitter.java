package com.itera.rag.splitter;

import com.itera.rag.embedding.EmbeddingProvider;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Splits text on sentence boundaries (.  !  ?  or blank lines), then groups sentences
 * until the chunk size limit is reached. Produces semantically coherent chunks for prose.
 */
@Component("sentenceDocumentSplitter")
public class SentenceDocumentSplitter implements DocumentSplitter {

    private static final Pattern SENTENCE_END = Pattern.compile("(?<=[.!?])\\s+|\\n{2,}");

    private final EmbeddingProvider embeddingProvider;

    public SentenceDocumentSplitter(EmbeddingProvider embeddingProvider) {
        this.embeddingProvider = embeddingProvider;
    }

    @Override
    public String getName() {
        return "Sentence Boundary";
    }

    @Override
    public String getDescription() {
        return "Splits on sentence boundaries (.!?), grouping sentences up to the chunk size limit";
    }

    @Override
    public List<Document> split(String text, SplitOptions options) {
        String[] sentences = SENTENCE_END.split(text);
        List<Document> chunks = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int index = 0;

        for (String sentence : sentences) {
            String s = sentence.strip();
            if (s.isEmpty()) continue;

            if (!current.isEmpty() && current.length() + s.length() + 1 > options.chunkSize()) {
                chunks.add(buildDocument(current.toString().strip(), index, options));
                String overlap = tailOf(current.toString(), options.chunkOverlap());
                current = new StringBuilder(overlap);
                if (!overlap.isEmpty()) current.append(' ');
                index++;
            }
            if (!current.isEmpty()) current.append(' ');
            current.append(s);
        }

        if (!current.isEmpty()) {
            chunks.add(buildDocument(current.toString().strip(), index, options));
        }
        return chunks;
    }

    private Document buildDocument(String content, int index, SplitOptions options) {
        return new Document(content, buildMetadata(index, options));
    }

    private Map<String, Object> buildMetadata(int index, SplitOptions options) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("documentId", options.documentId());
        metadata.put("documentName", options.documentName());
        metadata.put("chunkIndex", index);
        metadata.put("chunkName", options.documentName() + "_chunk_" + index);
        metadata.put("embeddingModel", embeddingProvider.getModelName());
        metadata.put("sourceType", "sentence");
        metadata.put("chunkSize", options.chunkSize());
        if (options.extraMetadata() != null) {
            metadata.putAll(options.extraMetadata());
        }
        return metadata;
    }

    private String tailOf(String text, int maxChars) {
        if (maxChars <= 0 || text.length() <= maxChars) return "";
        return text.substring(text.length() - maxChars);
    }
}
