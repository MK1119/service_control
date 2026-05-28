package com.sc.model.service;

import com.sc.model.entity.ModelProvider;

import java.util.List;
import java.util.Map;

/**
 * Health checker for model providers.
 * Periodically checks provider connectivity by calling the /v1/models endpoint
 * or equivalent.
 */
public interface ConnectivityChecker {

    /**
     * Check connectivity for a specific provider.
     *
     * @param provider the provider to check
     * @return true if the provider is reachable and responding
     */
    boolean checkProvider(ModelProvider provider);

    /**
     * Check connectivity for all active providers.
     *
     * @return map of provider ID to connectivity status (true = reachable)
     */
    Map<Long, Boolean> checkAllProviders();

    /**
     * Get a list of available model IDs from a provider.
     *
     * @param provider the provider to query
     * @return list of model identifiers returned by the provider
     */
    List<String> listRemoteModels(ModelProvider provider);

    /**
     * Run scheduled health checks and update provider statuses in the database.
     */
    void runHealthCheck();
}
