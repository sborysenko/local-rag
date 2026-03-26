package com.itera.service;

import com.itera.model.DbMetadata;
import com.itera.rag.query.QueryExpander;
import com.itera.rag.retriever.HybridRetriever;
import com.itera.rag.retriever.RagRetriever;
import com.itera.rag.retriever.RetrievedChunk;
import com.itera.rag.embedding.EmbeddingProviderFactory;
import com.itera.store.MetadataStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class RagQueryService {

    private static final Logger log = LoggerFactory.getLogger(RagQueryService.class);

    private static final String ANSWER_PROMPT = """
            You are a helpful assistant that answers questions based on provided context documents.

            Context:
            %s

            User question: %s

            Answer based solely on the context above. If the context does not contain enough information, say so.
            """;

    private final RagRetriever simpleRetriever;
    private final HybridRetriever hybridRetriever;
    private final QueryExpander queryExpander;
    private final MetadataStore metadataStore;
    private final EmbeddingProviderFactory providerFactory;

    public RagQueryService(
            RagRetriever simpleRetriever,
            HybridRetriever hybridRetriever,
            QueryExpander queryExpander,
            MetadataStore metadataStore,
            EmbeddingProviderFactory providerFactory) {
        this.simpleRetriever = simpleRetriever;
        this.hybridRetriever = hybridRetriever;
        this.queryExpander = queryExpander;
        this.metadataStore = metadataStore;
        this.providerFactory = providerFactory;
    }

    public List<String> expandQuery(String query, String model) {
        return queryExpander.expand(query, model);
    }

    public record ChunksResult(List<RetrievedChunk> chunks, List<String> prompts) {}

    public ChunksResult findChunks(List<String> dbNames, String query, String chunkingModel, int topK, double threshold) {
        List<String> prompts = queryExpander.expand(query, chunkingModel);
        List<String> allQueries = new ArrayList<>();
        allQueries.add(query);
        allQueries.addAll(prompts);

        Map<String, RetrievedChunk> bestChunks = new LinkedHashMap<>();

        for (String dbName : dbNames) {
            DbMetadata meta = metadataStore.loadMetadata(dbName);
            if (meta == null) continue;

            RagRetriever retriever = "Hybrid".equalsIgnoreCase(meta.retrieverType())
                    ? hybridRetriever : simpleRetriever;

            for (String q : allQueries) {
                List<RetrievedChunk> results = retriever.retrieve(q, topK, threshold, dbName);
                for (RetrievedChunk chunk : results) {
                    bestChunks.merge(chunk.id(), chunk,
                            (a, b) -> a.score() >= b.score() ? a : b);
                }
            }
        }

        List<RetrievedChunk> sorted = bestChunks.values().stream()
                .sorted(Comparator.comparingDouble(RetrievedChunk::score).reversed())
                .limit(topK)
                .toList();

        return new ChunksResult(sorted, prompts);
    }

    public record AiResult(List<RetrievedChunk> chunks, String answer) {}

    public AiResult runAi(List<String> dbNames, String query, String promptModel, String llmModel,
                          int topK, double threshold) {
        ChunksResult chunksResult = findChunks(dbNames, query, promptModel, topK, threshold);
        List<RetrievedChunk> chunks = chunksResult.chunks();

        if (chunks.isEmpty()) {
            return new AiResult(chunks, "No relevant context found for this query.");
        }

        String context = chunks.stream()
                .map(RetrievedChunk::format)
                .collect(Collectors.joining("\n\n---\n\n"));

        String prompt = ANSWER_PROMPT.formatted(context, query);

        try {
            ChatClient client = ChatClient.builder(providerFactory.createChat(llmModel)).build();
            String answer = client.prompt().user(prompt).call().content();
            return new AiResult(chunks, answer);
        } catch (Exception e) {
            log.error("LLM call failed: {}", e.getMessage());
            return new AiResult(chunks, "Error generating answer: " + e.getMessage());
        }
    }
}
