package com.itera.api.controller;

import com.itera.api.dto.FindChunksRequest;
import com.itera.api.dto.FindPromptsRequest;
import com.itera.api.dto.RunAiRequest;
import com.itera.rag.retriever.RetrievedChunk;
import com.itera.service.RagQueryService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class RagController {

    private final RagQueryService ragQueryService;

    public RagController(RagQueryService ragQueryService) {
        this.ragQueryService = ragQueryService;
    }

    @PostMapping("/find_prompts")
    public Map<String, Object> findPrompts(@RequestBody FindPromptsRequest req) {
        List<String> prompts = ragQueryService.expandQuery(req.query(), req.chunkingModel());
        return Map.of("prompts", prompts);
    }

    @PostMapping("/find_chunks")
    public Map<String, Object> findChunks(@RequestBody FindChunksRequest req) {
        RagQueryService.ChunksResult result = ragQueryService.findChunks(
                req.dbNames(), req.query(), req.chunkingModel(), req.topK(), req.threshold());
        List<String> chunkTexts = result.chunks().stream().map(RetrievedChunk::format).toList();
        return Map.of("chunks", chunkTexts, "prompts", result.prompts());
    }

    @PostMapping("/run_ai")
    public Map<String, Object> runAi(@RequestBody RunAiRequest req) {
        RagQueryService.AiResult result = ragQueryService.runAi(
                req.dbNames(), req.query(), req.promptModel(), req.llmModel(),
                req.topK(), req.threshold());
        List<String> chunkTexts = result.chunks().stream().map(RetrievedChunk::format).toList();
        return Map.of("chunks", chunkTexts, "answer", result.answer());
    }
}
