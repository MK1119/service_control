package com.sc.model.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sc.model.entity.ModelProvider;
import com.sc.model.entity.ModelRoute;
import com.sc.model.mapper.ModelRouteMapper;
import com.sc.model.service.ModelProviderService;
import com.sc.model.service.ModelRouter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Smart model routing implementation.
 * <p>
 * Resolution strategy:
 * 1. Find active routes matching tenantId and modelType.
 * 2. If tenant-specific routes exist, use them; otherwise fall back to global routes (tenantId=null).
 * 3. Sort by priority (descending), then apply weighted random selection.
 * 4. Skip providers with INACTIVE or ERROR status.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModelRouterImpl implements ModelRouter {

    private final ModelRouteMapper routeMapper;
    private final ModelProviderService providerService;

    /** Simple round-robin counter per modelType for non-tenant-specific fallback */
    private final Map<String, AtomicInteger> roundRobinCounters = new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public ModelProvider resolveProvider(Long tenantId, String modelType, String modelName) {
        // 1. Try tenant-specific routes first
        List<ModelRoute> routes = getActiveRoutes(tenantId, modelType);

        // 2. Fall back to global routes if no tenant-specific routes
        if (routes.isEmpty() && tenantId != null) {
            log.debug("No tenant-specific routes for tenant={}, modelType={}. Falling back to global routes.", tenantId, modelType);
            routes = getActiveRoutes(null, modelType);
        }

        if (routes.isEmpty()) {
            log.warn("No active routes found for tenant={}, modelType={}", tenantId, modelType);
            return null;
        }

        // 3. Filter out routes whose providers are inactive or errored
        List<ModelRoute> validRoutes = new ArrayList<>();
        for (ModelRoute route : routes) {
            ModelProvider provider = providerService.getProviderById(route.getProviderId());
            if (provider != null && "ACTIVE".equals(provider.getStatus())) {
                validRoutes.add(route);
            }
        }

        if (validRoutes.isEmpty()) {
            log.warn("All routed providers are inactive for tenant={}, modelType={}", tenantId, modelType);
            return null;
        }

        // 4. Weighted random selection
        ModelRoute selected = weightedRandomSelect(validRoutes);
        ModelProvider provider = providerService.getProviderById(selected.getProviderId());
        log.debug("Routed request to provider={} (routeId={}, weight={})",
                provider.getName(), selected.getId(), selected.getWeight());
        return provider;
    }

    @Override
    public String buildRequestUrl(ModelProvider provider, String path) {
        String baseUrl = provider.getBaseUrl();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl + path;
    }

    @Override
    public Map<String, String> getRequestHeaders(ModelProvider provider) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Content-Type", "application/json");

        String apiKey = provider.getApiKey();
        if (apiKey != null && !apiKey.isEmpty()) {
            headers.put("Authorization", "Bearer " + apiKey);
        }

        return headers;
    }

    @Override
    public List<ModelRoute> getActiveRoutes(Long tenantId, String modelType) {
        LambdaQueryWrapper<ModelRoute> wrapper = new LambdaQueryWrapper<>();
        if (tenantId != null) {
            wrapper.eq(ModelRoute::getTenantId, tenantId);
        } else {
            wrapper.isNull(ModelRoute::getTenantId);
        }
        wrapper.eq(ModelRoute::getModelType, modelType);
        wrapper.eq(ModelRoute::getStatus, "ACTIVE");
        wrapper.orderByDesc(ModelRoute::getPriority);
        return routeMapper.selectList(wrapper);
    }

    /**
     * Weighted random selection among routes.
     * Higher weight means higher probability of being selected.
     */
    private ModelRoute weightedRandomSelect(List<ModelRoute> routes) {
        int totalWeight = routes.stream().mapToInt(ModelRoute::getWeight).sum();
        if (totalWeight <= 0) {
            return routes.get(ThreadLocalRandom.current().nextInt(routes.size()));
        }

        int random = ThreadLocalRandom.current().nextInt(totalWeight);
        int cumulative = 0;
        for (ModelRoute route : routes) {
            cumulative += route.getWeight();
            if (random < cumulative) {
                return route;
            }
        }

        // Fallback (should not reach here)
        return routes.get(routes.size() - 1);
    }
}
