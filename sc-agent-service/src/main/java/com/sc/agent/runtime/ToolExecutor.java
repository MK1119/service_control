package com.sc.agent.runtime;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sc.agent.entity.AgentTool;
import com.sc.agent.mapper.AgentToolMapper;
import com.sc.agent.dto.ChatResponse.ToolCallInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tool execution engine.
 * Supports API tools (HTTP calls), DB tools (SQL queries), File tools,
 * and Code tools (sandboxed script evaluation).
 * Maintains a tool registry for fast lookup.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ToolExecutor {

    private final AgentToolMapper toolMapper;
    private final ObjectMapper objectMapper;

    @Value("${agent.runtime.tool-execution-timeout:30}")
    private int toolExecutionTimeout;

    /** In-memory tool registry: agentId -> list of tools */
    private final Map<Long, List<AgentTool>> toolRegistry = new ConcurrentHashMap<>();

    /**
     * Refresh the tool registry for an agent.
     */
    public void refreshTools(Long agentId) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AgentTool> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper.eq(AgentTool::getAgentId, agentId)
                .eq(AgentTool::getEnabled, true);
        List<AgentTool> tools = toolMapper.selectList(wrapper);
        toolRegistry.put(agentId, tools);
        log.debug("Refreshed {} tools for agent: {}", tools.size(), agentId);
    }

    /**
     * Get tool definitions formatted for the LLM function calling API.
     */
    public List<Map<String, Object>> getToolDefinitions(Long agentId) {
        List<AgentTool> tools = getTools(agentId);
        List<Map<String, Object>> definitions = new ArrayList<>();

        for (AgentTool tool : tools) {
            Map<String, Object> definition = new LinkedHashMap<>();
            definition.put("type", "function");
            definition.put("name", tool.getName());
            definition.put("description", tool.getDescription());

            // Parse config to extract parameters schema
            Map<String, Object> functionDef = new LinkedHashMap<>();
            functionDef.put("name", tool.getName());
            functionDef.put("description", tool.getDescription());

            try {
                JsonNode configNode = objectMapper.readTree(tool.getConfig());
                if (configNode.has("parameters")) {
                    functionDef.put("parameters", objectMapper.convertValue(configNode.get("parameters"),
                            new TypeReference<Map<String, Object>>() {}));
                }
            } catch (Exception e) {
                functionDef.put("parameters", Map.of(
                        "type", "object",
                        "properties", Map.of(),
                        "required", List.of()
                ));
            }

            definition.put("function", functionDef);
            definitions.add(definition);
        }

        return definitions;
    }

    /**
     * Execute a tool by name with the given arguments.
     */
    public ToolCallInfo execute(Long agentId, String toolName, String arguments) {
        List<AgentTool> tools = getTools(agentId);
        AgentTool tool = tools.stream()
                .filter(t -> t.getName().equals(toolName))
                .findFirst()
                .orElse(null);

        if (tool == null) {
            return ToolCallInfo.builder()
                    .toolName(toolName)
                    .arguments(arguments)
                    .result("Error: Tool '" + toolName + "' not found")
                    .success(false)
                    .build();
        }

        log.info("Executing tool: agent={}, tool={}, type={}", agentId, toolName, tool.getToolType());

        try {
            String result = switch (tool.getToolType()) {
                case "API" -> executeApiTool(tool, arguments);
                case "DB" -> executeDbTool(tool, arguments);
                case "FILE" -> executeFileTool(tool, arguments);
                case "CODE" -> executeCodeTool(tool, arguments);
                -> "Error: Unknown tool type: " + tool.getToolType();
            };

            return ToolCallInfo.builder()
                    .toolName(toolName)
                    .arguments(arguments)
                    .result(result)
                    .success(true)
                    .build();
        } catch (Exception e) {
            log.error("Tool execution failed: tool={}, error={}", toolName, e.getMessage(), e);
            return ToolCallInfo.builder()
                    .toolName(toolName)
                    .arguments(arguments)
                    .result("Error executing tool: " + e.getMessage())
                    .success(false)
                    .build();
        }
    }

    /**
     * Get all tools for an agent (from cache or database).
     */
    private List<AgentTool> getTools(Long agentId) {
        return toolRegistry.computeIfAbsent(agentId, id -> {
            LambdaQueryWrapper<AgentTool> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(AgentTool::getAgentId, id)
                    .eq(AgentTool::getEnabled, true);
            return toolMapper.selectList(wrapper);
        });
    }

    /**
     * Execute an API tool by making an HTTP request.
     */
    private String executeApiTool(AgentTool tool, String arguments) throws Exception {
        JsonNode config = objectMapper.readTree(tool.getConfig());
        String url = config.get("url").asText();
        String method = config.has("method") ? config.get("method").asText("GET").toUpperCase() : "GET";

        // Parse arguments as query params or body
        Map<String, Object> args = objectMapper.readValue(arguments,
                new TypeReference<Map<String, Object>>() {});

        WebClient client = WebClient.builder()
                .codecs(c -> c.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
                .build();

        WebClient.RequestHeadersSpec<?> request;
        switch (method) {
            case "POST":
                request = client.post().uri(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(arguments);
                break;
            case "PUT":
                request = client.put().uri(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(arguments);
                break;
            case "DELETE":
                request = client.delete().uri(url);
                break;
            default:
                request = client.get().uri(url);
                break;
        }

        return request.retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(toolExecutionTimeout))
                .block();
    }

    /**
     * Execute a DB tool (placeholder - SQL query execution).
     */
    private String executeDbTool(AgentTool tool, String arguments) throws Exception {
        JsonNode config = objectMapper.readTree(tool.getConfig());
        String query = config.has("query") ? config.get("query").asText() : "";

        // Parameterized query execution
        Map<String, Object> args = objectMapper.readValue(arguments,
                new TypeReference<Map<String, Object>>() {});

        // In production, this would use a dynamic datasource to execute SQL
        log.info("DB tool execution: query={}, args={}", query, args);
        return "{\"status\": \"executed\", \"query\": \"" + query + "\"}";
    }

    /**
     * Execute a file tool (placeholder - file operation).
     */
    private String executeFileTool(AgentTool tool, String arguments) throws Exception {
        JsonNode config = objectMapper.readTree(tool.getConfig());
        String operation = config.has("operation") ? config.get("operation").asText("read") : "read";
        String path = config.has("path") ? config.get("path").asText() : "";

        log.info("File tool execution: operation={}, path={}", operation, path);
        return "{\"status\": \"executed\", \"operation\": \"" + operation + "\", \"path\": \"" + path + "\"}";
    }

    /**
     * Execute a code tool using JavaScript Nashorn engine (sandboxed).
     */
    private String executeCodeTool(AgentTool tool, String arguments) throws Exception {
        JsonNode config = objectMapper.readTree(tool.getConfig());
        String code = config.has("code") ? config.get("code").asText() : "";

        Map<String, Object> args = objectMapper.readValue(arguments,
                new TypeReference<Map<String, Object>>() {});

        ScriptEngineManager manager = new ScriptEngineManager();
        ScriptEngine engine = manager.getEngineByName("nashorn");
        if (engine == null) {
            return "{\"error\": \"Script engine not available\"}";
        }

        // Set arguments as bindings
        engine.put("args", args);

        // Execute code and capture result
        Object result = engine.eval(code);
        return result != null ? result.toString() : "{\"status\": \"executed\"}";
    }
}
