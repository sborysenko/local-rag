package com.itera.rag.embedding;

import com.itera.config.AppProperties;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.MetadataMode;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.OllamaEmbeddingModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaOptions;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.stereotype.Component;

@Component
public class EmbeddingProviderFactory {

    private final AppProperties props;

    public EmbeddingProviderFactory(AppProperties props) {
        this.props = props;
    }

    public EmbeddingModel createEmbedding(String engine, String model) {
        return switch (engine) {
            case "OllamaEmbeddings" -> createOllamaEmbedding(model);
            case "OpenAIEmbeddings" -> createOpenAiEmbedding(model);
            default -> createHuggingFaceEmbedding(model); // HuggingFaceEmbeddings
        };
    }

    public ChatModel createChat(String llmModel) {
        if (llmModel != null && (llmModel.startsWith("gpt") || llmModel.startsWith("o1"))) {
            return createOpenAiChat(llmModel);
        }
        return createOllamaChat(llmModel != null ? llmModel : "llama3.1:latest");
    }

    private EmbeddingModel createOllamaEmbedding(String model) {
        OllamaApi api = OllamaApi.builder()
                .baseUrl(props.ollamaBaseUrl())
                .build();
        return OllamaEmbeddingModel.builder()
                .ollamaApi(api)
                .defaultOptions(OllamaOptions.builder().model(model).build())
                .build();
    }

    private EmbeddingModel createOpenAiEmbedding(String model) {
        OpenAiApi api = OpenAiApi.builder()
                .baseUrl(props.openaiBaseUrl())
                .apiKey(props.openaiApiKey())
                .build();
        return new OpenAiEmbeddingModel(api, MetadataMode.EMBED,
                OpenAiEmbeddingOptions.builder().model(model).build());
    }

    private EmbeddingModel createHuggingFaceEmbedding(String model) {
        OpenAiApi api = OpenAiApi.builder()
                .baseUrl("https://api-inference.huggingface.co/v1")
                .apiKey(props.huggingfaceApiKey())
                .build();
        return new OpenAiEmbeddingModel(api, MetadataMode.EMBED,
                OpenAiEmbeddingOptions.builder().model(model).build());
    }

    private ChatModel createOllamaChat(String model) {
        OllamaApi api = OllamaApi.builder()
                .baseUrl(props.ollamaBaseUrl())
                .build();
        return OllamaChatModel.builder()
                .ollamaApi(api)
                .defaultOptions(OllamaOptions.builder().model(model).build())
                .build();
    }

    private ChatModel createOpenAiChat(String model) {
        OpenAiApi api = OpenAiApi.builder()
                .baseUrl(props.openaiBaseUrl())
                .apiKey(props.openaiApiKey())
                .build();
        return OpenAiChatModel.builder()
                .openAiApi(api)
                .defaultOptions(OpenAiChatOptions.builder().model(model).build())
                .build();
    }
}
