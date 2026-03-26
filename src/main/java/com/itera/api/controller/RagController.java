package com.itera.api.controller;

import com.itera.api.dto.DocumentAddRequest;
import com.itera.api.dto.DocumentInfo;
import com.itera.api.dto.RagStatusResponse;
import com.itera.exception.RagException;
import com.itera.service.DocumentIngestionService;
import com.itera.service.RagService;
import com.itera.store.DocumentRegistry;
import com.itera.store.VectorStoreManager;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rag")
public class RagController {

    private final DocumentIngestionService ingestionService;
    private final DocumentRegistry documentRegistry;
    private final VectorStoreManager vectorStoreManager;
    private final RagService ragService;

    public RagController(
            DocumentIngestionService ingestionService,
            DocumentRegistry documentRegistry,
            VectorStoreManager vectorStoreManager,
            RagService ragService) {
        this.ingestionService = ingestionService;
        this.documentRegistry = documentRegistry;
        this.vectorStoreManager = vectorStoreManager;
        this.ragService = ragService;
    }

    @PostMapping("/documents")
    public ResponseEntity<DocumentInfo> addDocument(@Valid @RequestBody DocumentAddRequest request) {
        Map<String, Object> metadata = request.metadata() != null ? request.metadata() : Map.of();
        DocumentInfo info = ingestionService.ingest(
                request.content(), request.name(), request.splitterName(), metadata);
        return ResponseEntity.status(HttpStatus.CREATED).body(info);
    }

    @PostMapping(value = "/documents/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentInfo> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "splitterName", required = false) String splitterName) {
        if (file.isEmpty()) {
            throw new RagException("Uploaded file is empty");
        }
        DocumentInfo info = ingestionService.ingestFile(file, splitterName);
        return ResponseEntity.status(HttpStatus.CREATED).body(info);
    }

    @GetMapping("/documents")
    public ResponseEntity<List<DocumentInfo>> listDocuments() {
        return ResponseEntity.ok(documentRegistry.findAll());
    }

    @DeleteMapping("/documents/{id}")
    public ResponseEntity<Void> deleteDocument(@PathVariable String id) {
        DocumentInfo info = documentRegistry.findById(id)
                .orElseThrow(() -> new RagException("Document not found: " + id));
        vectorStoreManager.delete(info.chunkIds());
        documentRegistry.remove(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/status")
    public ResponseEntity<RagStatusResponse> getStatus() {
        return ResponseEntity.ok(ragService.getStatus());
    }
}
