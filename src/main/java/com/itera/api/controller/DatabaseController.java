package com.itera.api.controller;

import com.itera.api.dto.DbInfo;
import com.itera.store.MetadataStore;
import com.itera.store.VectorStoreManager;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DatabaseController {

    private final MetadataStore metadataStore;
    private final VectorStoreManager vectorStoreManager;

    public DatabaseController(MetadataStore metadataStore, VectorStoreManager vectorStoreManager) {
        this.metadataStore = metadataStore;
        this.vectorStoreManager = vectorStoreManager;
    }

    @GetMapping("/dbs_list")
    public List<DbInfo> listDbs() {
        return metadataStore.listDbs().stream()
                .map(name -> new DbInfo(name, metadataStore.loadMetadata(name)))
                .toList();
    }

    @GetMapping("/vector_dbs")
    public List<DbInfo> vectorDbs() {
        return listDbs();
    }

    @DeleteMapping("/remove_db/{dbName}")
    public ResponseEntity<Map<String, Object>> removeDb(@PathVariable String dbName) {
        if (metadataStore.loadMetadata(dbName) == null) {
            return ResponseEntity.notFound().build();
        }
        metadataStore.deleteDb(dbName);
        vectorStoreManager.evict(dbName);
        return ResponseEntity.ok(Map.of("status", "ok", "removed", dbName));
    }
}
