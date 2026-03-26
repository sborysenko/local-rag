package com.itera.api.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itera.service.IngestionService;
import com.itera.service.IngestionService.FileIngestionConfig;
import org.springframework.ai.document.Document;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class UploadController {

    private final IngestionService ingestionService;
    private final ObjectMapper objectMapper;

    public UploadController(IngestionService ingestionService, ObjectMapper objectMapper) {
        this.ingestionService = ingestionService;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> upload(
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam("filesInfo") String filesInfoJson,
            @RequestParam(value = "mode", defaultValue = "Simple") String mode,
            @RequestParam("engine") String engine,
            @RequestParam("model") String model,
            @RequestParam("dbName") String dbName) {
        try {
            List<FileIngestionConfig> configs = parseConfigs(filesInfoJson);
            ingestionService.createDb(dbName, engine, model, mode, files, configs);
            return ResponseEntity.ok(Map.of("ok", true, "dbName", dbName));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "error", e.getMessage()));
        }
    }

    @PostMapping("/preview_chunks")
    public ResponseEntity<Map<String, Object>> previewChunks(
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam("filesInfo") String filesInfoJson) {
        try {
            List<FileIngestionConfig> configs = parseConfigs(filesInfoJson);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < files.size(); i++) {
                FileIngestionConfig cfg = i < configs.size() ? configs.get(i) : null;
                List<Document> chunks = ingestionService.previewChunks(files.get(i), cfg != null ? cfg
                        : new FileIngestionConfig(files.get(i).getOriginalFilename(), files.get(i).getOriginalFilename(), "Recursive", "1000"));
                sb.append("=== ").append(files.get(i).getOriginalFilename()).append(" ===\n");
                sb.append("Total chunks: ").append(chunks.size()).append("\n\n");
                for (int j = 0; j < Math.min(chunks.size(), 10); j++) {
                    sb.append("[Chunk ").append(j + 1).append("]\n");
                    String text = chunks.get(j).getText();
                    sb.append(text, 0, Math.min(text.length(), 300));
                    if (text.length() > 300) sb.append("...");
                    sb.append("\n\n");
                }
                if (chunks.size() > 10) sb.append("... and ").append(chunks.size() - 10).append(" more chunks\n");
            }
            return ResponseEntity.ok(Map.of("ok", true, "chunks", sb.toString()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "error", e.getMessage()));
        }
    }

    private List<FileIngestionConfig> parseConfigs(String json) {
        try {
            List<Map<String, String>> raw = objectMapper.readValue(json, new TypeReference<>() {});
            return raw.stream().map(m -> new FileIngestionConfig(
                    m.get("fileName"), m.get("documentName"), m.get("chunker"), m.get("chunkSize")
            )).toList();
        } catch (Exception e) {
            return List.of();
        }
    }
}
