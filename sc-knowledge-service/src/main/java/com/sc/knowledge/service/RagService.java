package com.sc.knowledge.service;

import java.util.List;
import java.util.Map;

/**
 * RAG (Retrieval-Augmented Generation) service.
 * Provides vector search, hybrid search, and context assembly for LLM queries.
 */
public interface RagService {

    /**
     * Perform semantic vector similarity search.
     *
     * @param knowledgeBaseId the knowledge base to search
     * @param query           the search query
     * @param topK            number of results to return
     * @param threshold       minimum similarity score (0-1)
     * @return list of matching chunks with relevance scores
     */
    List<Map<String, Object>> vectorSearch(Long knowledgeBaseId, String query, int topK, double threshold);

    /**
     * Perform hybrid search combining vector similarity and keyword matching.
     *
     * @param knowledgeBaseId the knowledge base to search
     * @param query           the search query
     * @param keyword         the keyword for text matching
     * @param topK            number of results to return
     * @return list of matching chunks with relevance scores
     */
    List<Map<String, Object>> hybridSearch(Long knowledgeBaseId, String query, String keyword, int topK);

    /**
     * Build RAG context from search results for LLM consumption.
     * Assembles retrieved chunks into a formatted context string
     * with relevance scores and source attribution.
     *
     * @param knowledgeBaseId the knowledge base to search
     * @param query           the user query
     * @param topK            number of chunks to retrieve
     * @return map containing "context" (formatted text), "sources" (metadata), and "scores"
     */
    Map<String, Object> buildRagContext(Long knowledgeBaseId, String query, int topK);
}
