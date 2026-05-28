package com.sc.model.service;

import com.sc.model.entity.ModelProvider;
import com.sc.model.entity.ModelRoute;

import java.util.Map;

/**
 * Smart model routing service.
 * Resolves which provider should handle a given model request based on tenant config,
 * model type, and load balancing strategy.
 */
public interface ModelRouter {

    /**
     * Resolve the target provider for a chat completion request.
     *
     * @param tenantId  tenant ID (null for global/default route)
     * @param modelType model type: CHAT, EMBEDDING, COMPLETION, IMAGE
     * @param modelName optional specific model name filter
     * @return resolved provider configuration
     */
    ModelProvider resolveProvider(Long tenantId, String modelType, String modelName);

    /**
     * Build the full request URL for a resolved provider.
     *
     * @param provider the resolved provider
     * @param path     the API path, e.g. "/v1/chat/completions"
     * @return full URL string
     */
    String buildRequestUrl(ModelProvider provider, String path);

    /**
     * Get request headers (including Authorization) for a provider.
     *
     * @param provider the provider
     * @return map of header name to value
     */
    Map<String, String> getRequestHeaders(ModelProvider provider);

    /**
     * Get active routing rules.
     */
    java.util.List<ModelRoute> getActiveRoutes(Long tenantId, String modelType);
}
