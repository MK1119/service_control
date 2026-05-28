package com.sc.model.service.impl;

import com.sc.model.client.ModelClient;
import com.sc.model.entity.ModelProvider;
import com.sc.model.service.ConnectivityChecker;
import com.sc.model.service.ModelProviderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Checks provider connectivity by calling /v1/models endpoint.
 * Runs periodically to keep provider status up to date.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConnectivityCheckerImpl implements ConnectivityChecker {

    private final ModelClient modelClient;
    private final ModelProviderService providerService;

    /** Cache of last known connectivity status per provider ID */
    private final Map<Long, Boolean> connectivityCache = new ConcurrentHashMap<>();

    @Override
    public boolean checkProvider(ModelProvider provider) {
        try {
            List<String> models = listRemoteModels(provider);
            boolean reachable = models != null && !models.isEmpty();
            connectivityCache.put(provider.getId(), reachable);

            // Update provider status if changed
            String newStatus = reachable ? "ACTIVE" : "ERROR";
            if (!newStatus.equals(provider.getStatus())) {
                provider.setStatus(newStatus);
                providerService.updateProvider(provider);
                log.info("Provider '{}' connectivity status changed to {} (found {} models)",
                        provider.getName(), newStatus, models != null ? models.size() : 0);
            }

            return reachable;
        } catch (Exception e) {
            log.warn("Health check failed for provider '{}': {}", provider.getName(), e.getMessage());
            connectivityCache.put(provider.getId(), false);

            if (!"ERROR".equals(provider.getStatus())) {
                provider.setStatus("ERROR");
                providerService.updateProvider(provider);
                log.warn("Provider '{}' marked as ERROR", provider.getName());
            }
            return false;
        }
    }

    @Override
    public Map<Long, Boolean> checkAllProviders() {
        Map<Long, Boolean> results = new LinkedHashMap<>();
        List<ModelProvider> providers = providerService.listActiveProviders();

        for (ModelProvider provider : providers) {
            boolean reachable = checkProvider(provider);
            results.put(provider.getId(), reachable);
        }

        log.info("Health check completed for {} providers: {}", providers.size(), results);
        return results;
    }

    @Override
    public List<String> listRemoteModels(ModelProvider provider) {
        try {
            return modelClient.listModels(provider);
        } catch (Exception e) {
            log.error("Failed to list models from provider '{}': {}", provider.getName(), e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Run health checks every 5 minutes.
     */
    @Override
    @Scheduled(fixedDelay = 300000, initialDelay = 60000)
    public void runHealthCheck() {
        log.info("Starting scheduled health check for all providers...");
        try {
            checkAllProviders();
        } catch (Exception e) {
            log.error("Scheduled health check failed: {}", e.getMessage(), e);
        }
    }

    /**
     * Get cached connectivity status for a provider.
     */
    public Boolean getCachedStatus(Long providerId) {
        return connectivityCache.get(providerId);
    }
}
