package com.sc.agent.runtime;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sc.agent.dto.ChatResponse;
import com.sc.agent.dto.ChatResponse.ToolCallInfo;
import com.sc.agent.entity.Agent;
import com.sc.agent.entity.AgentMemory;
import com.sc.agent.entity.AgentSession;
import com.sc.agent.service.AgentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.FluxSink;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Core Agent execution runner.
 * Implements the ReAct (Reason + Act) loop pattern:
 * <p>
 * 1. Think   - Call LLM to reason about the user's message
 * 2. Act     - LLM decides to call a tool (function calling)
 * 3. Observe - Execute the tool and feed results back
 * 4. Repeat  - Continue until LLM produces a final answer or max iterations reached
 * <p>
 * Supports both streaming (SSE) and synchronous execution modes.
 * Integrates with sc-model-service for LLM calls and manages conversation memory.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AgentRunner {

    private final AgentService agentService;
    private final MemoryManager memoryManager;
    private final ToolExecutor toolExecutor;
    private final HookManager hookManager;
    private final ObjectMapper objectMapper;

    @Value("${agent.runtime.default-max-iterations:15}")
    private int defaultMaxIterations;

    @Value("${agent.runtime.default-temperature:0.7}")
    private double defaultTemperature;

    @Value("${agent.runtime.default-max-tokens:4096}")
    private int defaultMaxTokens;

    @Value("${model-service.base-url:http://localhost:8082}")
    private String modelServiceBaseUrl;

    private static final int MAX_ITERATIONS = 20;
    private static final String REACT_SYSTEM_PROMPT_SUFFIX = """

            You have access to the following tools:
            %s

            When you need to use a tool, respond with a function call in the following format:
            {"tool_call": {"name": "tool_name", "arguments": {"arg1": "value1"}}}

            When you have finished reasoning and have a final answer, respond normally without a tool call.
            Always think step by step before acting.
            """;

    /**
     * Run the agent synchronously and return the final response.
     */
    public ChatResponse run(String sessionId, String userMessage) {
        AgentSession session = agentService.getSession(sessionId);
        if (session == null) {
            throw new IllegalArgumentException("Session not found: " + sessionId);
        }

        Agent agent = agentService.getById(session.getAgentId());
        if (agent == null) {
            throw new IllegalArgumentException("Agent not found: " + session.getAgentId());
        }

        // Initialize tools and hooks
        toolExecutor.refreshTools(agent.getId());
        hookManager.refreshHooks(agent.getId());

        // Store user message in memory
        memoryManager.store(sessionId, agent.getId(), "USER", userMessage, null);

        int maxIterations = agent.getMaxIterations() != null ? agent.getMaxIterations() : defaultMaxIterations;
        AtomicInteger iteration = new AtomicInteger(0);
        List<ToolCallInfo> allToolCalls = new ArrayList<>();
        StringBuilder finalAnswer = new StringBuilder();

        // ReAct loop
        while (iteration.get() < maxIterations) {
            iteration.incrementAndGet();
            log.debug("Agent loop iteration: {}/{}", iteration.get(), maxIterations);

            try {
                // Build context messages from memory
                List<Map<String, String>> messages = buildMessages(agent, sessionId);

                // Add tool definitions
                List<Map<String, Object>> toolDefs = toolExecutor.getToolDefinitions(agent.getId());

                // Call LLM
                String llmResponse = callLlm(agent, messages, toolDefs, false);

                // Parse LLM response for tool calls
                ToolCallInfo toolCall = parseToolCall(llmResponse);

                if (toolCall != null) {
                    // Execute tool
                    log.info("Agent decided to call tool: {}", toolCall.getToolName());

                    // Fire BEFORE_TOOL hooks
                    hookManager.executeHooks(agent.getId(), "BEFORE_TOOL", Map.of(
                            "sessionId", sessionId,
                            "toolName", toolCall.getToolName(),
                            "arguments", toolCall.getArguments()
                    ));

                    // Execute the tool
                    ToolCallInfo result = toolExecutor.execute(agent.getId(),
                            toolCall.getToolName(), toolCall.getArguments());

                    // Fire AFTER_TOOL hooks
                    hookManager.executeHooks(agent.getId(), "AFTER_TOOL", Map.of(
                            "sessionId", sessionId,
                            "toolName", toolCall.getToolName(),
                            "result", result.getResult(),
                            "success", result.isSuccess()
                    ));

                    allToolCalls.add(result);

                    // Store tool call and result in memory
                    String toolCallJson = objectMapper.writeValueAsString(Map.of(
                            "name", toolCall.getToolName(),
                            "arguments", toolCall.getArguments()
                    ));
                    memoryManager.store(sessionId, agent.getId(), "ASSISTANT",
                            "[Tool Call: " + toolCall.getToolName() + "]", toolCallJson);
                    memoryManager.store(sessionId, agent.getId(), "TOOL",
                            result.getResult(), null);

                } else {
                    // No tool call - this is the final answer
                    finalAnswer.append(llmResponse);
                    memoryManager.store(sessionId, agent.getId(), "ASSISTANT", llmResponse, null);
                    break;
                }

            } catch (Exception e) {
                log.error("Agent loop error at iteration {}: {}", iteration.get(), e.getMessage(), e);

                // Fire ON_ERROR hooks
                hookManager.executeHooks(agent.getId(), "ON_ERROR", Map.of(
                        "sessionId", sessionId,
                        "iteration", iteration.get(),
                        "error", e.getMessage()
                ));

                finalAnswer.append("I encountered an error while processing your request: ").append(e.getMessage());
                memoryManager.store(sessionId, agent.getId(), "ASSISTANT", finalAnswer.toString(), null);
                break;
            }
        }

        if (iteration.get() >= maxIterations && finalAnswer.isEmpty()) {
            finalAnswer.append("I've reached the maximum number of iterations. Here's what I found so far based on the tool results.");
            memoryManager.store(sessionId, agent.getId(), "ASSISTANT", finalAnswer.toString(), null);
        }

        // Fire ON_COMPLETE hooks
        hookManager.executeHooks(agent.getId(), "ON_COMPLETE", Map.of(
                "sessionId", sessionId,
                "iterations", iteration.get(),
                "toolCallsCount", allToolCalls.size()
        ));

        // Update session last active time
        AgentSession sessionUpdate = agentService.getSession(sessionId);
        if (sessionUpdate != null) {
            sessionUpdate.setLastActiveTime(java.time.LocalDateTime.now());
        }

        return ChatResponse.builder()
                .sessionId(sessionId)
                .content(finalAnswer.toString())
                .toolCalls(allToolCalls)
                .done(true)
                .build();
    }

    /**
     * Run the agent in streaming mode, emitting partial responses via SSE.
     */
    public Flux<String> runStreaming(String sessionId, String userMessage) {
        return Flux.create(sink -> {
            try {
                AgentSession session = agentService.getSession(sessionId);
                if (session == null) {
                    sink.next(sseEvent("error", "Session not found: " + sessionId));
                    sink.complete();
                    return;
                }

                Agent agent = agentService.getById(session.getAgentId());
                if (agent == null) {
                    sink.next(sseEvent("error", "Agent not found: " + session.getAgentId()));
                    sink.complete();
                    return;
                }

                // Initialize tools and hooks
                toolExecutor.refreshTools(agent.getId());
                hookManager.refreshHooks(agent.getId());

                // Store user message
                memoryManager.store(sessionId, agent.getId(), "USER", userMessage, null);

                int maxIterations = agent.getMaxIterations() != null ? agent.getMaxIterations() : defaultMaxIterations;
                int iteration = 0;
                StringBuilder finalAnswer = new StringBuilder();

                // ReAct loop with streaming
                while (iteration < maxIterations) {
                    iteration++;

                    List<Map<String, String>> messages = buildMessages(agent, sessionId);
                    List<Map<String, Object>> toolDefs = toolExecutor.getToolDefinitions(agent.getId());

                    // Stream LLM response
                    StringBuilder llmResponse = new StringBuilder();
                    try {
                        Flux<String> stream = callLlmStreaming(agent, messages, toolDefs);
                        stream.subscribe(
                                chunk -> {
                                    llmResponse.append(chunk);
                                    sink.next(sseEvent("chunk", chunk));
                                },
                                error -> {
                                    log.error("Streaming error: {}", error.getMessage());
                                    sink.next(sseEvent("error", error.getMessage()));
                                },
                                () -> {} // Don't complete yet, we may loop
                        );
                        // Wait for stream to complete
                        Thread.sleep(100);
                    } catch (Exception e) {
                        sink.next(sseEvent("error", "LLM streaming failed: " + e.getMessage()));
                        break;
                    }

                    // Parse for tool calls
                    ToolCallInfo toolCall = parseToolCall(llmResponse.toString());

                    if (toolCall != null) {
                        sink.next(sseEvent("tool_call", toolCall.getToolName()));

                        hookManager.executeHooks(agent.getId(), "BEFORE_TOOL", Map.of(
                                "sessionId", sessionId,
                                "toolName", toolCall.getToolName()
                        ));

                        ToolCallInfo result = toolExecutor.execute(agent.getId(),
                                toolCall.getToolName(), toolCall.getArguments());

                        hookManager.executeHooks(agent.getId(), "AFTER_TOOL", Map.of(
                                "sessionId", sessionId,
                                "toolName", toolCall.getToolName(),
                                "success", result.isSuccess()
                        ));

                        sink.next(sseEvent("tool_result", result.getResult()));

                        // Store in memory
                        memoryManager.store(sessionId, agent.getId(), "ASSISTANT",
                                "[Tool Call: " + toolCall.getToolName() + "]", null);
                        memoryManager.store(sessionId, agent.getId(), "TOOL",
                                result.getResult(), null);

                    } else {
                        finalAnswer.append(llmResponse);
                        memoryManager.store(sessionId, agent.getId(), "ASSISTANT",
                                llmResponse.toString(), null);
                        break;
                    }
                }

                // Fire ON_COMPLETE hooks
                hookManager.executeHooks(agent.getId(), "ON_COMPLETE", Map.of(
                        "sessionId", sessionId,
                        "iterations", iteration
                ));

                sink.next(sseEvent("done", finalAnswer.toString()));
                sink.complete();

            } catch (Exception e) {
                log.error("Streaming agent run failed: {}", e.getMessage(), e);
                sink.next(sseEvent("error", e.getMessage()));
                sink.complete();
            }
        }, FluxSink.OverflowStrategy.BUFFER);
    }

    /**
     * Build the messages list for LLM context from agent config and memory.
     */
    private List<Map<String, String>> buildMessages(Agent agent, String sessionId) {
        List<Map<String, String>> messages = new ArrayList<>();

        // System prompt
        if (agent.getSystemPrompt() != null && !agent.getSystemPrompt().isBlank()) {
            messages.add(Map.of("role", "system", "content", agent.getSystemPrompt()));
        }

        // Conversation history from memory
        List<Map<String, String>> historyMessages = memoryManager.buildContextMessages(sessionId, null);
        messages.addAll(historyMessages);

        return messages;
    }

    /**
     * Call the LLM via sc-model-service.
     */
    private String callLlm(Agent agent, List<Map<String, String>> messages,
                           List<Map<String, Object>> tools, boolean stream) {
        try {
            Map<String, Object> requestBody = buildLlmRequest(agent, messages, tools, stream);
            String requestJson = objectMapper.writeValueAsString(requestBody);

            log.debug("Calling LLM: modelId={}, messages={}", agent.getModelId(), messages.size());

            WebClient client = WebClient.builder()
                    .codecs(c -> c.defaultCodecs().maxInMemorySize(16 * 1024 * 1024))
                    .build();

            String response = client.post()
                    .uri(modelServiceBaseUrl + "/api/model/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestJson)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(120))
                    .block();

            // Parse the response to extract the assistant's message content
            return extractContentFromResponse(response);

        } catch (Exception e) {
            log.error("LLM call failed: {}", e.getMessage(), e);
            throw new RuntimeException("LLM call failed: " + e.getMessage(), e);
        }
    }

    /**
     * Call the LLM in streaming mode.
     */
    private Flux<String> callLlmStreaming(Agent agent, List<Map<String, String>> messages,
                                          List<Map<String, Object>> tools) {
        try {
            Map<String, Object> requestBody = buildLlmRequest(agent, messages, tools, true);
            String requestJson = objectMapper.writeValueAsString(requestBody);

            WebClient client = WebClient.builder()
                    .codecs(c -> c.defaultCodecs().maxInMemorySize(16 * 1024 * 1024))
                    .build();

            return client.post()
                    .uri(modelServiceBaseUrl + "/api/model/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestJson)
                    .accept(MediaType.TEXT_EVENT_STREAM)
                    .retrieve()
                    .bodyToFlux(String.class)
                    .timeout(Duration.ofSeconds(300))
                    .map(this::extractStreamContent);

        } catch (Exception e) {
            log.error("LLM streaming call failed: {}", e.getMessage(), e);
            return Flux.error(new RuntimeException("LLM streaming call failed: " + e.getMessage(), e));
        }
    }

    /**
     * Build the LLM request body in OpenAI-compatible format.
     */
    private Map<String, Object> buildLlmRequest(Agent agent, List<Map<String, String>> messages,
                                                List<Map<String, Object>> tools, boolean stream) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("messages", messages);

        // Model ID from agent config
        if (agent.getModelId() != null) {
            request.put("model", String.valueOf(agent.getModelId()));
        }

        // Temperature and max tokens
        double temp = agent.getTemperature() != null ?
                agent.getTemperature().doubleValue() : defaultTemperature;
        request.put("temperature", temp);

        int maxTokens = agent.getMaxTokens() != null ? agent.getMaxTokens() : defaultMaxTokens;
        request.put("max_tokens", maxTokens);

        // Streaming flag
        request.put("stream", stream);

        // Tools for function calling
        if (tools != null && !tools.isEmpty()) {
            request.put("tools", tools);
        }

        return request;
    }

    /**
     * Extract content from LLM response (handles both OpenAI format and raw text).
     */
    private String extractContentFromResponse(String response) {
        try {
            JsonNode root = objectMapper.readTree(response);

            // OpenAI format: choices[0].message.content
            if (root.has("choices") && root.get("choices").isArray() && root.get("choices").size() > 0) {
                JsonNode choice = root.get("choices").get(0);
                if (choice.has("message")) {
                    JsonNode message = choice.get("message");
                    if (message.has("content")) {
                        return message.get("content").asText();
                    }
                }
            }

            // Direct content field
            if (root.has("content")) {
                return root.get("content").asText();
            }

            // Fallback: return raw response
            return response;
        } catch (Exception e) {
            return response;
        }
    }

    /**
     * Extract content from a streaming SSE data chunk.
     */
    private String extractStreamContent(String chunk) {
        if (chunk == null || chunk.isBlank()) {
            return "";
        }

        // Handle SSE format: "data: {...}"
        String data = chunk;
        if (chunk.startsWith("data: ")) {
            data = chunk.substring(6);
        }

        if ("[DONE]".equals(data.trim())) {
            return "";
        }

        try {
            JsonNode root = objectMapper.readTree(data);
            if (root.has("choices") && root.get("choices").isArray() && root.get("choices").size() > 0) {
                JsonNode delta = root.get("choices").get(0);
                if (delta.has("delta") && delta.get("delta").has("content")) {
                    return delta.get("delta").get("content").asText();
                }
            }
        } catch (Exception e) {
            // Return raw data if parsing fails
            return data;
        }

        return "";
    }

    /**
     * Parse the LLM response to detect tool calls.
     * Returns null if no tool call is detected (meaning it's a final answer).
     */
    private ToolCallInfo parseToolCall(String response) {
        if (response == null || response.isBlank()) {
            return null;
        }

        try {
            JsonNode root = objectMapper.readTree(response);

            // Check for OpenAI function calling format
            if (root.has("choices") && root.get("choices").isArray() && root.get("choices").size() > 0) {
                JsonNode choice = root.get("choices").get(0);
                if (choice.has("message") && choice.get("message").has("tool_calls")) {
                    JsonNode toolCalls = choice.get("message").get("tool_calls");
                    if (toolCalls.isArray() && toolCalls.size() > 0) {
                        JsonNode toolCall = toolCalls.get(0);
                        String functionName = toolCall.get("function").get("name").asText();
                        String arguments = toolCall.get("function").get("arguments").asText();
                        return ToolCallInfo.builder()
                                .toolName(functionName)
                                .arguments(arguments)
                                .success(true)
                                .build();
                    }
                }
            }

            // Check for custom tool_call format in content
            if (response.contains("\"tool_call\"")) {
                JsonNode root2 = objectMapper.readTree(response);
                if (root2.has("tool_call")) {
                    JsonNode tc = root2.get("tool_call");
                    String toolName = tc.get("name").asText();
                    String arguments = objectMapper.writeValueAsString(tc.get("arguments"));
                    return ToolCallInfo.builder()
                            .toolName(toolName)
                            .arguments(arguments)
                            .success(true)
                            .build();
                }
            }

        } catch (JsonProcessingException e) {
            // Not valid JSON or no tool call - treat as final answer
            log.debug("No tool call detected in response");
        } catch (Exception e) {
            log.debug("Error parsing tool call: {}", e.getMessage());
        }

        return null;
    }

    /**
     * Format a string as an SSE event.
     */
    private String sseEvent(String event, String data) {
        return "event: " + event + "\ndata: " + data + "\n\n";
    }
}
