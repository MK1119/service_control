package com.sc.knowledge.service.impl;

import cn.hutool.core.util.StrUtil;
import com.sc.common.exception.ServiceException;
import com.sc.knowledge.entity.DocumentChunk;
import com.sc.knowledge.entity.KnowledgeBase;
import com.sc.knowledge.mapper.DocumentChunkMapper;
import com.sc.knowledge.mapper.KnowledgeBaseMapper;
import com.sc.knowledge.service.EmbeddingService;
import com.sc.knowledge.service.RagService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RagServiceImpl implements RagService {

    private final DocumentChunkMapper chunkMapper;
    private final KnowledgeBaseMapper knowledgeBaseMapper;
    private final EmbeddingService embeddingService;

    @Value("${knowledge.rag.similarity-threshold:0.7}")
    private double defaultThreshold;

    @Value("${knowledge.rag.max-results:10}")
    private int defaultMaxResults;

    @Override
    public List<Map<String, Object>> vectorSearch(Long knowledgeBaseId, String query, int topK, double threshold) {
        // Validate knowledge base exists
        KnowledgeBase kb = knowledgeBaseMapper.selectById(knowledgeBaseId);
        if (kb == null) {
            throw new ServiceException(404, "Knowledge base not found: " + knowledgeBaseId);
        }

        // Generate query embedding
        List<Float> queryVector = embeddingService.embed(query);
        String vectorStr = embeddingService.toVectorString(queryVector);

        // Execute vector similarity search via pgvector
        List<DocumentChunk> results = chunkMapper.vectorSearch(knowledgeBaseId, vectorStr, topK);

        // Filter by similarity threshold and build response
        return results.stream()
                .map(chunk -> {
                    double score = calculateScore(chunk, queryVector);
                    Map<String, Object> result = new HashMap<>();
                    result.put("chunkId", chunk.getId());
                    result.put("content", chunk.getContent());
                    result.put("score", Math.round(score * 10000.0) / 10000.0);
                    result.put("documentId", chunk.getDocumentId());
                    result.put("metadata", parseMetadata(chunk.getMetadata()));
                    return result;
                })
                .filter(r -> (double) r.get("score") >= threshold)
                .collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> hybridSearch(Long knowledgeBaseId, String query, String keyword, int topK) {
        // Validate knowledge base exists
        KnowledgeBase kb = knowledgeBaseMapper.selectById(knowledgeBaseId);
        if (kb == null) {
            throw new ServiceException(404, "Knowledge base not found: " + knowledgeBaseId);
        }

        // Generate query embedding
        List<Float> queryVector = embeddingService.embed(query);
        String vectorStr = embeddingService.toVectorString(queryVector);

        // Execute hybrid search (vector + keyword via pgvector)
        List<DocumentChunk> results = chunkMapper.hybridSearch(knowledgeBaseId, vectorStr, keyword, topK);

        // Build response with combined scores
        return results.stream()
                .map(chunk -> {
                    double score = calculateScore(chunk, queryVector);
                    Map<String, Object> result = new HashMap<>();
                    result.put("chunkId", chunk.getId());
                    result.put("content", chunk.getContent());
                    result.put("score", Math.round(score * 10000.0) / 10000.0);
                    result.put("documentId", chunk.getDocumentId());
                    result.put("metadata", parseMetadata(chunk.getMetadata()));
                    return result;
                })
                .collect(Collectors.toList());
    }

    @Override
    public Map<String, Object> buildRagContext(Long knowledgeBaseId, String query, int topK) {
        // Retrieve relevant chunks
        List<Map<String, Object>> searchResults = vectorSearch(knowledgeBaseId, query, topK, defaultThreshold);

        if (searchResults.isEmpty()) {
            Map<String, Object> emptyResult = new HashMap<>();
            emptyResult.put("context", "");
            emptyResult.put("sources", List.of());
            emptyResult.put("scores", List.of());
            emptyResult.put("query", query);
            return emptyResult;
        }

        // Assemble context string with numbered references
        StringBuilder contextBuilder = new StringBuilder();
        List<Map<String, Object>> sources = new ArrayList<>();
        List<Double> scores = new ArrayList<>();

        for (int i = 0; i < searchResults.size(); i++) {
            Map<String, Object> result = searchResults.get(i);
            String content = (String) result.get("content");
            double score = (double) result.get("score");

            // Format as reference block
            contextBuilder.append("[Reference ").append(i + 1).append("]\n");
            contextBuilder.append(content).append("\n\n");

            // Collect source info
            Map<String, Object> source = new HashMap<>();
            source.put("chunkId", result.get("chunkId"));
            source.put("documentId", result.get("documentId"));
            source.put("score", score);
            source.put("metadata", result.get("metadata"));
            sources.add(source);
            scores.add(score);
        }

        Map<String, Object> ragResult = new HashMap<>();
        ragResult.put("context", contextBuilder.toString().trim());
        ragResult.put("sources", sources);
        ragResult.put("scores", scores);
        ragResult.put("query", query);
        ragResult.put("resultCount", searchResults.size());

        log.info("Built RAG context: query='{}', results={}", query, searchResults.size());
        return ragResult;
    }

    // ==================== Private Helpers ====================

    private double calculateScore(DocumentChunk chunk, List<Float> queryVector) {
        if (StrUtil.isBlank(chunk.getEmbedding())) {
            return 0.0;
        }
        List<Float> chunkVector = parseVectorString(chunk.getEmbedding());
        return embeddingService.cosineSimilarity(queryVector, chunkVector);
    }

    private List<Float> parseVectorString(String vectorStr) {
        if (StrUtil.isBlank(vectorStr) || "[]".equals(vectorStr)) {
            return List.of();
        }
        String cleaned = vectorStr.replaceAll("[\\[\\]\\s]", "");
        String[] parts = cleaned.split(",");
        List<Float> vector = new ArrayList<>(parts.length);
        for (String part : parts) {
            vector.add(Float.parseFloat(part.trim()));
        }
        return vector;
    }

    private Map<String, Object> parseMetadata(String metadataJson) {
        if (StrUtil.isBlank(metadataJson) || "null".equals(metadataJson)) {
            return Map.of();
        }
        try {
            // Simple JSON parsing without Jackson dependency
            Map<String, Object> metadata = new HashMap<>();
            String cleaned = metadataJson.replaceAll("[{}\"]", "");
            String[] pairs = cleaned.split(",");
            for (String pair : pairs) {
                String[] kv = pair.split(":");
                if (kv.length == 2) {
                    metadata.put(kv[0].trim(), kv[1].trim());
                }
            }
            return metadata;
        } catch (Exception e) {
            log.warn("Failed to parse metadata JSON: {}", metadataJson);
            return Map.of("raw", metadataJson);
        }
    }
}
