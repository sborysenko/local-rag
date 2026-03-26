package com.itera.api.controller;

import com.itera.service.OllamaModelService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ModelController {

    private static final Map<String, List<String>> EMBEDDING_MODELS = Map.of(
            "HuggingFaceEmbeddings", List.of(
                    "sentence-transformers/all-MiniLM-L6-v2",
                    "sentence-transformers/all-mpnet-base-v2",
                    "intfloat/e5-base-v2",
                    "intfloat/multilingual-e5-large"
            ),
            "OllamaEmbeddings", List.of(
                    "nomic-embed-text:latest",
                    "mxbai-embed-large:latest",
                    "bge-m3:latest"
            ),
            "OpenAIEmbeddings", List.of(
                    "text-embedding-3-small",
                    "text-embedding-3-large"
            )
    );

    private final OllamaModelService ollamaModelService;

    public ModelController(OllamaModelService ollamaModelService) {
        this.ollamaModelService = ollamaModelService;
    }

    @GetMapping("/models")
    public List<String> embeddingModels(@RequestParam(defaultValue = "HuggingFaceEmbeddings") String engine) {
        return EMBEDDING_MODELS.getOrDefault(engine, List.of());
    }

    @GetMapping("/chunking_models")
    public List<String> chunkingModels() {
        List<String> models = new ArrayList<>(ollamaModelService.listModels());
        models.add("gpt-4o-mini");
        return models;
    }

    @GetMapping("/llm_models")
    public List<String> llmModels() {
        List<String> models = new ArrayList<>(ollamaModelService.listModels());
        models.add("gpt-4o-mini");
        return models;
    }

    @GetMapping("/chunkers")
    public List<String> chunkers() {
        return List.of("Recursive", "Article split", "Numbering split");
    }
}
