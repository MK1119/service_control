package com.sc.agent.runtime;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sc.agent.entity.AgentMemory;
import com.sc.agent.mapper.AgentMemoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Memory management for agent conversations.
 * Handles storage, retrieval, token counting, and context window management.
 * Implements sliding window summarization when context exceeds token limits.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MemoryManager {

    private final AgentMemoryMapper memoryMapper;
    private final ObjectMapper objectMapper;

    @Value("${agent.runtime.max-context-tokens:8192}")
    private int maxContextTokens;

    @Value("${agent.runtime.summarization-threshold:0.8}")
    private double summarizationThreshold;

    /**
     * Store a conversation message in memory.
     */
    public AgentMemory store(String sessionId, Long agentId, String role, String content, String toolCalls) {
        AgentMemory memory = new AgentMemory();
        memory.setSessionId(sessionId);
        memory.setAgentId(agentId);
        memory.setRole(role);
        memory.setContent(content);
        memory.setToolCalls(toolCalls);
        memory.setTokenCount(estimateTokenCount(content));
        memory.setCreateTime(LocalDateTime.now());
        memoryMapper.insert(memory);

        log.debug("Stored memory: session={}, role={}, tokens={}", sessionId, role, memory.getTokenCount());
        return memory;
    }

    /**
     * Retrieve conversation history for a session, ordered by creation time.
     */
    public List<AgentMemory> getHistory(String sessionId) {
        LambdaQueryWrapper<AgentMemory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AgentMemory::getSessionId, sessionId)
                .orderByAsc(AgentMemory::getCreateTime);
        return memoryMapper.selectList(wrapper);
    }

    /**
     * Build the messages list for LLM context, managing token limits.
     * Returns a list of message maps suitable for the OpenAI-compatible API format.
     * Applies sliding window summarization if context exceeds the token limit.
     */
    public List<Map<String, String>> buildContextMessages(String sessionId, String systemPrompt) {
        List<AgentMemory> history = getHistory(sessionId);
        List<Map<String, String>> messages = new ArrayList<>();

        // Add system prompt
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            messages.add(Map.of("role", "system", "content", systemPrompt));
        }

        // Calculate total tokens and build message list
        int totalTokens = estimateTokenCount(systemPrompt);
        List<AgentMemory> selectedMessages = new ArrayList<>();

        // Work backwards from most recent to fit within context window
        for (int i = history.size() - 1; i >= 0; i--) {
            AgentMemory mem = history.get(i);
            int msgTokens = mem.getTokenCount() != null ? mem.getTokenCount() : estimateTokenCount(mem.getContent());

            if (totalTokens + msgTokens > maxContextTokens * summarizationThreshold) {
                break;
            }
            selectedMessages.add(0, mem);
            totalTokens += msgTokens;
        }

        // If we had to truncate, add a summarization marker
        if (selectedMessages.size() < history.size()) {
            int skippedCount = history.size() - selectedMessages.size();
            log.info("Context window truncation: skipped {} messages for session={}", skippedCount, sessionId);
            messages.add(Map.of("role", "system",
                    "content", "[System: Earlier conversation history (" + skippedCount + " messages) has been truncated to fit context window.]"));
        }

        // Convert to message format
        for (AgentMemory mem : selectedMessages) {
            if ("TOOL".equals(mem.getRole())) {
                // Tool results are stored as tool role messages
                messages.add(Map.of("role", "tool", "content",
                        mem.getContent() != null ? mem.getContent() : ""));
            } else {
                messages.add(Map.of("role", mem.getRole().toLowerCase(), "content",
                        mem.getContent() != null ? mem.getContent() : ""));
            }
        }

        return messages;
    }

    /**
     * Get total token count for a session.
     */
    public int getSessionTokenCount(String sessionId) {
        List<AgentMemory> history = getHistory(sessionId);
        return history.stream()
                .mapToInt(m -> m.getTokenCount() != null ? m.getTokenCount() : 0)
                .sum();
    }

    /**
     * Clear all memory for a session.
     */
    public void clearSession(String sessionId) {
        LambdaQueryWrapper<AgentMemory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AgentMemory::getSessionId, sessionId);
        memoryMapper.delete(wrapper);
        log.info("Cleared memory for session: {}", sessionId);
    }

    /**
     * Simple token count estimation.
     * Uses a rough heuristic: ~4 characters per token for English,
     * ~2 characters per token for CJK characters.
     */
    private int estimateTokenCount(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (char c : text.toCharArray()) {
            if (c > 0x4E00 && c < 0x9FFF) {
                // CJK characters: roughly 1 token each
                count += 1;
            } else {
                // Other characters: roughly 4 chars per token
                count += 1;
            }
        }
        return Math.max(1, count / 3);
    }
}
