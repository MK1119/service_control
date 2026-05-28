package com.sc.knowledge.controller;

import com.sc.knowledge.service.RagService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/knowledge")
@RequiredArgsConstructor
public class RagController {

    private final RagService ragService;

    /**
     * Semantic vector search across a knowledge base.
     *
     * Request body:
     * {
     *   "knowledgeBaseId": 1,
     *   "query": "What is machine learning?",
     *   "topK": 5,
     *   "threshold": 0.7
     * }
     */
    @PostMapping("/search")
    public ResponseEntity<Map<String, Object>> search(@RequestBody Map<String, Object> request) {
        try {
            Long knowledgeBaseId = Long.valueOf(request.get("knowledgeBaseId").toString());
            String query = (String) request.get("query");
            int topK = request.containsKey("topK") ? Integer.parseInt(request.get("topK").toString()) : 10;
            double threshold = request.containsKey("threshold") ? Double.parseDouble(request.get("threshold").toString()) : 0.7;

            List<Map<String, Object>> results = ragService.vectorSearch(knowledgeBaseId, query, topK, threshold);

            return ResponseEntity.ok(Map.of(
                    "code", 200,
                    "data", results,
                    "total", results.size()
            ));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("code", 500, "message", e.getMessage()));
        }
    }

    /**
     * RAG query: retrieve relevant context and return assembled context for LLM.
     *
     * Request body:
     * {
     *   "knowledgeBaseId": 1,
     *   "query": "How does the recommendation system work?",
     *   "topK": 5
     * }
     *
     * Response:
     * {
     *   "code": 200,
     *   "data": {
     *     "context": "[Reference 1]\n...",
     *     "sources": [...],
     *     "scores": [0.95, 0.87, ...],
     *     "query": "...",
     *     "resultCount": 3
     *   }
     * }
     */
    @PostMapping("/rag")
    public ResponseEntity<Map<String, Object>> rag(@RequestBody Map<String, Object> request) {
        try {
            Long knowledgeBaseId = Long.valueOf(request.get("knowledgeBaseId").toString());
            String query = (String) request.get("query");
            int topK = request.containsKey("topK") ? Integer.parseInt(request.get("topK").toString()) : 5;

            Map<String, Object> ragResult = ragService.buildRagContext(knowledgeBaseId, query, topK);

            return ResponseEntity.ok(Map.of(
                    "code", 200,
                    "data", ragResult
            ));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("code", 500, "message", e.getMessage()));
        }
    }

    /**
     * Hybrid search: combine vector similarity with keyword matching.
     *
     * Request body:
     * {
     *   "knowledgeBaseId": 1,
     *   "query": "What is deep learning?",
     *   "keyword": "neural network",
     *   "topK": 5
     * }
     */
    @PostMapping("/search/hybrid")
    public ResponseEntity<Map<String, Object>> hybridSearch(@RequestBody Map<String, Object> request) {
        try {
            Long knowledgeBaseId = Long.valueOf(request.get("knowledgeBaseId").toString());
            String query = (String) request.get("query");
            String keyword = (String) request.get("keyword");
            int topK = request.containsKey("topK") ? Integer.parseInt(request.get("topK").toString()) : 10;

            List<Map<String, Object>> results = ragService.hybridSearch(knowledgeBaseId, query, keyword, topK);

            return ResponseEntity.ok(Map.of(
                    "code", 200,
                    "data", results,
                    "total", results.size()
            ));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("code", 500, "message", e.getMessage()));
        }
    }
}
