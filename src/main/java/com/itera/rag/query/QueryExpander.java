package com.itera.rag.query;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itera.rag.embedding.EmbeddingProviderFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class QueryExpander {

    private static final Logger log = LoggerFactory.getLogger(QueryExpander.class);

    private static final String EXPAND_PROMPT = """
            You are given an original user search query:
            "%s"

            Generate exactly 5 different variants of this query for searching in a text.
            Variants should be semantically similar but phrased differently.
            Return a JSON array of 5 strings only, no other text. Example: ["variant1","variant2","variant3","variant4","variant5"]
            """;

    private final EmbeddingProviderFactory providerFactory;
    private final ObjectMapper objectMapper;

    public QueryExpander(EmbeddingProviderFactory providerFactory, ObjectMapper objectMapper) {
        this.providerFactory = providerFactory;
        this.objectMapper = objectMapper;
    }

    public List<String> expand(String query, String modelName) {
        if (modelName == null || modelName.isBlank()) {
            return List.of(query);
        }
        try {
            ChatClient client = ChatClient.builder(providerFactory.createChat(modelName)).build();
            String response = client.prompt()
                    .user(EXPAND_PROMPT.formatted(query))
                    .call()
                    .content();

            // Parse JSON array from response
            String json = extractJsonArray(response);
            List<String> variants = objectMapper.readValue(json,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
            return variants.isEmpty() ? List.of(query) : variants;
        } catch (Exception e) {
            log.warn("Query expansion failed for model {}: {}", modelName, e.getMessage());
            return List.of(query);
        }
    }

    private String extractJsonArray(String text) {
        int start = text.indexOf('[');
        int end = text.lastIndexOf(']');
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1);
        }
        return "[]";
    }
}
