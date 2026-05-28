package com.sc.knowledge.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sc.knowledge.entity.KnowledgeDocument;
import com.sc.knowledge.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/knowledge/document")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    /**
     * Upload a document to a knowledge base.
     */
    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> upload(
            @RequestParam Long knowledgeBaseId,
            @RequestParam("file") MultipartFile file) {
        try {
            KnowledgeDocument doc = documentService.uploadDocument(knowledgeBaseId, file);
            return ResponseEntity.ok(Map.of(
                    "code", 200,
                    "data", doc,
                    "message", "Document uploaded and processing started"
            ));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("code", 500, "message", e.getMessage()));
        }
    }

    /**
     * Page query documents within a knowledge base.
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> page(
            @RequestParam Long knowledgeBaseId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            IPage<KnowledgeDocument> result = documentService.pageQuery(knowledgeBaseId, page, size);
            return ResponseEntity.ok(Map.of(
                    "code", 200,
                    "data", result.getRecords(),
                    "total", result.getTotal()
            ));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("code", 500, "message", e.getMessage()));
        }
    }

    /**
     * Get document details.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getById(@PathVariable Long id) {
        try {
            KnowledgeDocument doc = documentService.getDocument(id);
            return ResponseEntity.ok(Map.of("code", 200, "data", doc));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("code", 404, "message", e.getMessage()));
        }
    }

    /**
     * Delete a document and its chunks.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Long id) {
        try {
            boolean success = documentService.deleteDocument(id);
            return ResponseEntity.ok(Map.of(
                    "code", success ? 200 : 500,
                    "message", success ? "Deleted" : "Delete failed"
            ));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("code", 500, "message", e.getMessage()));
        }
    }

    /**
     * Re-process a failed document.
     */
    @PostMapping("/{id}/reprocess")
    public ResponseEntity<Map<String, Object>> reprocess(@PathVariable Long id) {
        try {
            KnowledgeDocument doc = documentService.reprocessDocument(id);
            return ResponseEntity.ok(Map.of(
                    "code", 200,
                    "data", doc,
                    "message", "Reprocessing started"
            ));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("code", 500, "message", e.getMessage()));
        }
    }
}
