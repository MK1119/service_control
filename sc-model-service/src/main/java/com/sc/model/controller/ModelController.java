package com.sc.model.controller;

import com.sc.common.core.domain.R;
import com.sc.model.client.ModelClient;
import com.sc.model.entity.ModelProvider;
import com.sc.model.service.ModelProviderService;
import com.sc.model.service.ModelRouter;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.util.*;

/**
 * REST API for model operations.
 * <ul>
 *   <li>POST /api/model/chat/completions - Proxy chat completion to resolved provider</li>
 *   <li>GET  /api/model/list - List all available models across providers</li>
 * </ul>
 */
@Slf4j
@RestController
@RequestMapping("/api/model")
@RequiredArgsConstructor
public class ModelController {

    private final ModelRouter modelRouter;
    private final ModelClient modelClient;
    private final ModelProviderService providerService;

    /**
     * Proxy a chat completion request to the appropriate model provider.
     * Uses smart routing to determine which provider should handle the request.
     *
     * Request body should follow OpenAI format:
     * {
     *   "model": "gpt-4o",
     *   "messages": [{"role": "user", "content": "Hello"}],
     *   "stream": false,
     *   "temperature": 0.7
     * }
     */
    @PostMapping("/chat/completions")
    public Object chatCompletions(@RequestBody ChatCompletionRequest request,
                                  @RequestHeader(value = "X-Tenant-Id", required = false) Long tenantId,
                                  @RequestHeader(value = "X-Model-Type", defaultValue = "CHAT") String modelType) {
        log.info("Chat completion request: model={}, tenant={}, stream={}", request.getModel(), tenantId, request.isStream());

        // Resolve the target provider
        ModelProvider provider = modelRouter.resolveProvider(tenantId, modelType, request.getModel());
        if (provider == null) {
            throw new RuntimeException("No available provider for model: " + request.getModel());
        }

        log.info("Resolved provider: {} (url={})", provider.getName(), provider.getBaseUrl());

        // Build the request body as a JSON string
        String requestBody = serializeRequest(request);

        // Handle streaming response
        if (request.isStream()) {
            return handleStreamingRequest(provider, requestBody);
        }

        // Handle non-streaming response
        String response = modelClient.chatCompletion(provider, requestBody);
        return parseResponse(response);
    }

    /**
     * List all available models across all active providers.
     * Merges models from cloud providers and local models.
     */
    @GetMapping("/list")
    public R<List<ModelInfo>> listModels() {
        List<ModelInfo> allModels = new ArrayList<>();

        // Get models from cloud providers
        List<ModelProvider> activeProviders = providerService.listActiveProviders();
        for (ModelProvider provider : activeProviders) {
            try {
                List<String> remoteModels = modelClient.listModels(provider);
                for (String modelId : remoteModels) {
                    ModelInfo info = new ModelInfo();
                    info.setModelId(modelId);
                    info.setProviderName(provider.getName());
                    info.setProviderId(provider.getId());
                    info.setProviderType(provider.getType());
                    allModels.add(info);
                }
            } catch (Exception e) {
                log.warn("Failed to list models from provider '{}': {}", provider.getName(), e.getMessage());
            }
        }

        // Get local models
        List<com.sc.model.entity.LocalModel> localModels = providerService.listRunningLocalModels();
        for (com.sc.model.entity.LocalModel localModel : localModels) {
            ModelProvider localProvider = providerService.getProviderById(localModel.getProviderId());
            ModelInfo info = new ModelInfo();
            info.setModelId(localModel.getName());
            info.setProviderName(localProvider != null ? localProvider.getName() : "Local");
            info.setProviderId(localModel.getProviderId());
            info.setProviderType("LOCAL");
            info.setEndpoint(localModel.getEndpoint());
            allModels.add(info);
        }

        return R.success(allModels);
    }

    // ---- Internal helpers ----

    /**
     * Handle streaming (SSE) chat completion requests.
     * Returns a SseEmitter that forwards chunks from the model API.
     */
    private SseEmitter handleStreamingRequest(ModelProvider provider, String requestBody) {
        SseEmitter emitter = new SseEmitter(300000L); // 5 minute timeout

        Flux<String> flux = modelClient.chatCompletionStream(provider, requestBody);

        flux.subscribe(
                chunk -> {
                    try {
                        emitter.send(SseEmitter.event().data(chunk));
                    } catch (Exception e) {
                        log.error("Failed to send SSE chunk: {}", e.getMessage());
                        emitter.completeWithError(e);
                    }
                },
                error -> {
                    log.error("Streaming error: {}", error.getMessage());
                    emitter.completeWithError(error);
                },
                () -> {
                    log.debug("Streaming completed for provider={}", provider.getName());
                    emitter.complete();
                }
        );

        return emitter;
    }

    /**
     * Serialize a ChatCompletionRequest to a JSON string for the upstream API.
     */
    private String serializeRequest(ChatCompletionRequest request) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.node.ObjectNode node = mapper.createObjectNode();

            node.put("model", request.getModel());
            node.set("messages", mapper.valueToTree(request.getMessages()));
            node.put("stream", request.isStream());

            if (request.getTemperature() != null) {
                node.put("temperature", request.getTemperature());
            }
            if (request.getMaxTokens() != null) {
                node.put("max_tokens", request.getMaxTokens());
            }
            if (request.getTopP() != null) {
                node.put("top_p", request.getTopP());
            }

            // Forward any extra fields
            if (request.getExtra() != null) {
                for (Map.Entry<String, Object> entry : request.getExtra().entrySet()) {
                    node.set(entry.getKey(), mapper.valueToTree(entry.getValue()));
                }
            }

            return mapper.writeValueAsString(node);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize request", e);
        }
    }

    /**
     * Parse the upstream API response into a structured object.
     */
    private Object parseResponse(String responseBody) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            return mapper.readValue(responseBody, Object.class);
        } catch (Exception e) {
            log.error("Failed to parse response: {}", e.getMessage());
            Map<String, Object> errorResponse = new LinkedHashMap<>();
            errorResponse.put("error", "Failed to parse upstream response");
            errorResponse.put("raw", responseBody);
            return errorResponse;
        }
    }

    // ---- Request/Response DTOs ----

    @Data
    public static class ChatCompletionRequest {
        private String model;
        private List<Map<String, String>> messages;
        private boolean stream = false;
        private Double temperature;
        private Integer maxTokens;
        private Double topP;
        private Map<String, Object> extra;
    }

    @Data
    public static class ModelInfo {
        private String modelId;
        private String providerName;
        private Long providerId;
        private String providerType;
        private String endpoint;
    }
}
