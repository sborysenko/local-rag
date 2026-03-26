package com.itera.api.controller;

import com.itera.api.dto.ChunkInfo;
import com.itera.api.dto.SplitPreviewRequest;
import com.itera.api.dto.SplitterInfo;
import com.itera.rag.splitter.DocumentSplitter;
import com.itera.rag.splitter.SplitOptions;
import jakarta.validation.Valid;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
@RequestMapping("/api/splitters")
public class SplitterController {

    private final Map<String, DocumentSplitter> allSplitters;
    private final DocumentSplitter defaultSplitter;

    public SplitterController(
            Map<String, DocumentSplitter> allSplitters,
            @Qualifier("fixedSizeDocumentSplitter") DocumentSplitter defaultSplitter) {
        this.allSplitters = allSplitters;
        this.defaultSplitter = defaultSplitter;
    }

    @GetMapping
    public ResponseEntity<List<SplitterInfo>> listSplitters() {
        List<SplitterInfo> infos = allSplitters.entrySet().stream()
                .map(e -> new SplitterInfo(
                        e.getKey(),
                        e.getValue().getName(),
                        e.getValue().getDescription()
                ))
                .toList();
        return ResponseEntity.ok(infos);
    }

    @PostMapping("/preview")
    public ResponseEntity<List<ChunkInfo>> previewSplit(@Valid @RequestBody SplitPreviewRequest request) {
        DocumentSplitter splitter = request.splitterName() != null && !request.splitterName().isBlank()
                ? allSplitters.getOrDefault(request.splitterName(), defaultSplitter)
                : defaultSplitter;

        SplitOptions options = new SplitOptions(
                request.chunkSize(),
                request.chunkOverlap(),
                "preview",
                "preview",
                Map.of()
        );

        List<Document> chunks = splitter.split(request.text(), options);
        AtomicInteger idx = new AtomicInteger(0);
        List<ChunkInfo> result = chunks.stream()
                .map(doc -> new ChunkInfo(
                        idx.getAndIncrement(),
                        doc.getText(),
                        doc.getText().length(),
                        doc.getMetadata()
                ))
                .toList();

        return ResponseEntity.ok(result);
    }
}
