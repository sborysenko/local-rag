package com.itera.service;

import com.itera.api.dto.ChatResponse;
import com.itera.api.dto.SourceRef;
import com.itera.model.LlmModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class LlmService {

    private static final Logger log = LoggerFactory.getLogger(LlmService.class);
    private static final int EXCERPT_MAX_LENGTH = 200;

    private final ChatClient chatClient;
    private final RagService ragService;

    public LlmService(ChatClient chatClient, RagService ragService) {
        this.chatClient = chatClient;
        this.ragService = ragService;
    }

    public ChatResponse chat(String question, String modelCode) {
        List<Document> context = ragService.retrieveContext(question);
        String systemPrompt = buildSystemPrompt(context);

        log.debug("Sending question to LLM with {} context documents, model={}",
                context.size(), modelCode != null ? modelCode : "default");

        String answer;
        if (modelCode != null && !modelCode.isBlank()) {
            String modelName = LlmModel.fromCode(modelCode)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown model code: " + modelCode))
                    .getModelName();
            answer = chatClient.prompt()
                    .system(systemPrompt)
                    .user(question)
                    .options(OpenAiChatOptions.builder().model(modelName).build())
                    .call()
                    .content();
        } else {
            answer = chatClient.prompt()
                    .system(systemPrompt)
                    .user(question)
                    .call()
                    .content();
        }

        List<SourceRef> sources = context.stream()
                .map(this::toSourceRef)
                .toList();

        return new ChatResponse(answer, sources);
    }

    private String buildSystemPrompt(List<Document> context) {
        if (context.isEmpty()) {
            return "You are a helpful assistant. Answer the user's question as accurately as possible.";
        }
        StringBuilder sb = new StringBuilder(
                "You are a helpful assistant. Answer the user's question using ONLY the context provided below. " +
                "If the context does not contain enough information to answer, say so clearly.\n\n" +
                "--- CONTEXT ---\n"
        );
        for (int i = 0; i < context.size(); i++) {
            Document doc = context.get(i);
            String chunkName = (String) doc.getMetadata().getOrDefault("chunkName", "chunk-" + i);
            sb.append("[").append(chunkName).append("]\n");
            sb.append(doc.getText()).append("\n\n");
        }
        sb.append("--- END CONTEXT ---");
        return sb.toString();
    }

    private SourceRef toSourceRef(Document doc) {
        Map<String, Object> meta = doc.getMetadata();
        String documentId = (String) meta.getOrDefault("documentId", "");
        String documentName = (String) meta.getOrDefault("documentName", "");
        String chunkName = (String) meta.getOrDefault("chunkName", "");
        String content = doc.getText();
        String excerpt = content.length() > EXCERPT_MAX_LENGTH
                ? content.substring(0, EXCERPT_MAX_LENGTH) + "…"
                : content;
        return new SourceRef(documentId, documentName, chunkName, excerpt);
    }
}
