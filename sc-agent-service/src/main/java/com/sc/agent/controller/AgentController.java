package com.sc.agent.controller;

import com.sc.agent.dto.ChatRequest;
import com.sc.agent.dto.ChatResponse;
import com.sc.agent.entity.Agent;
import com.sc.agent.entity.AgentMemory;
import com.sc.agent.entity.AgentSession;
import com.sc.agent.runtime.AgentRunner;
import com.sc.agent.runtime.MemoryManager;
import com.sc.agent.service.AgentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Agent REST API controller.
 * Provides endpoints for chatting with agents, managing sessions, and retrieving history.
 */
@Slf4j
@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;
    private final AgentRunner agentRunner;
    private final MemoryManager memoryManager;

    /**
     * Send a message to an agent.
     * Supports both synchronous and streaming (SSE) responses.
     *
     * POST /api/agent/chat
     */
    @PostMapping("/chat")
    public Object chat(@RequestBody ChatRequest request) {
        log.info("Chat request: agentId={}, sessionId={}, stream={}",
                request.getAgentId(), request.getSessionId(), request.isStream());

        // Create session if needed
        String sessionId = request.getSessionId();
        if (sessionId == null || sessionId.isBlank()) {
            AgentSession session = agentService.createSession(
                    request.getAgentId(),
                    request.getTenantId(),
                    request.getUserId()
            );
            sessionId = session.getSessionId();
        }

        // Verify session exists
        AgentSession existingSession = agentService.getSession(sessionId);
        if (existingSession == null) {
            return ResponseEntity.badRequest().body(
                    Map.of("code", 400, "message", "Session not found: " + sessionId));
        }

        if (request.isStream()) {
            // Return SSE stream
            Flux<String> stream = agentRunner.runStreaming(sessionId, request.getMessage());
            return stream.contentType(MediaType.TEXT_EVENT_STREAM);
        } else {
            // Synchronous response
            ChatResponse response = agentRunner.run(sessionId, request.getMessage());
            return ResponseEntity.ok(Map.of("code", 200, "data", response));
        }
    }

    /**
     * List sessions for a user/tenant.
     *
     * GET /api/agent/sessions?tenantId=1&userId=1&agentId=1
     */
    @GetMapping("/sessions")
    public ResponseEntity<Map<String, Object>> listSessions(
            @RequestParam Long tenantId,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long agentId) {

        List<AgentSession> sessions = agentService.listSessions(tenantId, userId, agentId);
        return ResponseEntity.ok(Map.of("code", 200, "data", sessions));
    }

    /**
     * Get conversation history for a session.
     *
     * GET /api/agent/sessions/{id}/history
     */
    @GetMapping("/sessions/{sessionId}/history")
    public ResponseEntity<Map<String, Object>> getSessionHistory(@PathVariable String sessionId) {
        AgentSession session = agentService.getSession(sessionId);
        if (session == null) {
            return ResponseEntity.ok(Map.of("code", 404, "message", "Session not found"));
        }

        List<AgentMemory> history = memoryManager.getHistory(sessionId);
        int tokenCount = memoryManager.getSessionTokenCount(sessionId);

        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("data", history);
        result.put("tokenCount", tokenCount);
        result.put("session", session);
        return ResponseEntity.ok(result);
    }

    /**
     * Close a session.
     *
     * POST /api/agent/sessions/{sessionId}/close
     */
    @PostMapping("/sessions/{sessionId}/close")
    public ResponseEntity<Map<String, Object>> closeSession(@PathVariable String sessionId) {
        agentService.closeSession(sessionId);
        return ResponseEntity.ok(Map.of("code", 200, "message", "Session closed"));
    }

    /**
     * Clear session history.
     *
     * DELETE /api/agent/sessions/{sessionId}/history
     */
    @DeleteMapping("/sessions/{sessionId}/history")
    public ResponseEntity<Map<String, Object>> clearHistory(@PathVariable String sessionId) {
        memoryManager.clearSession(sessionId);
        return ResponseEntity.ok(Map.of("code", 200, "message", "History cleared"));
    }

    /**
     * Health check endpoint.
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "code", 200,
                "service", "sc-agent-service",
                "status", "UP"
        ));
    }
}
