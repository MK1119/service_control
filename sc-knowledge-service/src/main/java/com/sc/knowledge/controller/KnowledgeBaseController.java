package com.sc.knowledge.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sc.common.core.domain.R;
import com.sc.knowledge.entity.KnowledgeBase;
import com.sc.knowledge.service.KnowledgeBaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/knowledge/base")
@RequiredArgsConstructor
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;

    /**
     * Page query knowledge bases.
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String tenantId) {
        IPage<KnowledgeBase> result = knowledgeBaseService.pageQuery(page, size, name, tenantId);
        return ResponseEntity.ok(Map.of(
                "code", 200,
                "data", result.getRecords(),
                "total", result.getTotal()
        ));
    }

    /**
     * Get knowledge base detail with document/chunk counts.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getById(@PathVariable Long id) {
        try {
            KnowledgeBase kb = knowledgeBaseService.getDetail(id);
            return ResponseEntity.ok(Map.of("code", 200, "data", kb));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("code", 404, "message", e.getMessage()));
        }
    }

    /**
     * Create a new knowledge base.
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@RequestBody KnowledgeBase knowledgeBase) {
        try {
            KnowledgeBase created = knowledgeBaseService.createKnowledgeBase(knowledgeBase);
            return ResponseEntity.ok(Map.of("code", 200, "data", created, "message", "Created"));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("code", 500, "message", e.getMessage()));
        }
    }

    /**
     * Update an existing knowledge base.
     */
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> update(@PathVariable Long id, @RequestBody KnowledgeBase knowledgeBase) {
        try {
            knowledgeBase.setId(id);
            KnowledgeBase updated = knowledgeBaseService.updateKnowledgeBase(knowledgeBase);
            return ResponseEntity.ok(Map.of("code", 200, "data", updated, "message", "Updated"));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("code", 500, "message", e.getMessage()));
        }
    }

    /**
     * Delete a knowledge base.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Long id) {
        try {
            boolean success = knowledgeBaseService.deleteKnowledgeBase(id);
            return ResponseEntity.ok(Map.of(
                    "code", success ? 200 : 500,
                    "message", success ? "Deleted" : "Delete failed"
            ));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("code", 500, "message", e.getMessage()));
        }
    }
}
