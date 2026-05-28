package com.sc.agent.runtime;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sc.agent.entity.AgentHook;
import com.sc.agent.mapper.AgentHookMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hook execution manager.
 * Manages lifecycle hooks that fire before/after tool execution, on errors, and on completion.
 * Supports both webhook (HTTP) and inline script hooks.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HookManager {

    private final AgentHookMapper hookMapper;
    private final ObjectMapper objectMapper;

    /** Cached hooks per agent */
    private final Map<Long, List<AgentHook>> hookCache = new ConcurrentHashMap<>();

    /**
     * Refresh hooks for an agent from the database.
     */
    public void refreshHooks(Long agentId) {
        LambdaQueryWrapper<AgentHook> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AgentHook::getAgentId, agentId)
                .eq(AgentHook::getEnabled, true)
                .orderByAsc(AgentHook::getPriority);
        List<AgentHook> hooks = hookMapper.selectList(wrapper);
        hookCache.put(agentId, hooks);
        log.debug("Refreshed {} hooks for agent: {}", hooks.size(), agentId);
    }

    /**
     * Execute hooks for a given hook type.
     *
     * @param agentId  the agent ID
     * @param hookType the hook type (BEFORE_TOOL, AFTER_TOOL, ON_ERROR, ON_COMPLETE)
     * @param context  the hook context data
     */
    public void executeHooks(Long agentId, String hookType, Map<String, Object> context) {
        List<AgentHook> hooks = getHooks(agentId);
        List<AgentHook> matchingHooks = hooks.stream()
                .filter(h -> hookType.equals(h.getHookType()))
                .toList();

        if (matchingHooks.isEmpty()) {
            return;
        }

        log.info("Executing {} hooks for agent: {} ({} hooks)", hookType, agentId, matchingHooks.size());

        for (AgentHook hook : matchingHooks) {
            try {
                executeSingleHook(hook, context);
            } catch (Exception e) {
                log.error("Hook execution failed: hookId={}, type={}, error={}",
                        hook.getId(), hookType, e.getMessage(), e);
            }
        }
    }

    /**
     * Execute a single hook (webhook or script).
     */
    private void executeSingleHook(AgentHook hook, Map<String, Object> context) {
        if (hook.getEndpoint() != null && !hook.getEndpoint().isBlank()) {
            executeWebhook(hook, context);
        } else if (hook.getScript() != null && !hook.getScript().isBlank()) {
            executeScript(hook, context);
        }
    }

    /**
     * Execute a webhook hook by making an HTTP POST request.
     */
    private void executeWebhook(AgentHook hook, Map<String, Object> context) {
        try {
            String payload = objectMapper.writeValueAsString(context);

            WebClient client = WebClient.builder()
                    .codecs(c -> c.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
                    .build();

            String response = client.post()
                    .uri(hook.getEndpoint())
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(payload)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(10))
                    .block();

            log.debug("Webhook executed: hookId={}, endpoint={}, response={}",
                    hook.getId(), hook.getEndpoint(), response);
        } catch (Exception e) {
            log.error("Webhook execution failed: hookId={}, endpoint={}, error={}",
                    hook.getId(), hook.getEndpoint(), e.getMessage());
        }
    }

    /**
     * Execute a script hook using the JavaScript engine.
     */
    private void executeScript(AgentHook hook, Map<String, Object> context) {
        try {
            ScriptEngineManager manager = new ScriptEngineManager();
            ScriptEngine engine = manager.getEngineByName("nashorn");
            if (engine == null) {
                log.warn("Script engine not available for hook: {}", hook.getId());
                return;
            }

            // Provide context data to the script
            engine.put("context", context);
            engine.put("agentId", hook.getAgentId());

            Object result = engine.eval(hook.getScript());
            log.debug("Script hook executed: hookId={}, result={}", hook.getId(), result);
        } catch (Exception e) {
            log.error("Script hook execution failed: hookId={}, error={}",
                    hook.getId(), e.getMessage());
        }
    }

    /**
     * Get hooks for an agent (from cache or database).
     */
    private List<AgentHook> getHooks(Long agentId) {
        return hookCache.computeIfAbsent(agentId, id -> {
            LambdaQueryWrapper<AgentHook> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(AgentHook::getAgentId, id)
                    .eq(AgentHook::getEnabled, true)
                    .orderByAsc(AgentHook::getPriority);
            return hookMapper.selectList(wrapper);
        });
    }

    /**
     * Clear hook cache for an agent.
     */
    public void clearCache(Long agentId) {
        hookCache.remove(agentId);
    }
}
