package com.sc.model.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sc.model.entity.LocalModel;
import com.sc.model.entity.ModelProvider;

import java.util.List;

/**
 * Service for managing AI model providers and local models.
 */
public interface ModelProviderService extends IService<ModelProvider> {

    /**
     * Add a new model provider.
     */
    ModelProvider addProvider(ModelProvider provider);

    /**
     * Update an existing model provider.
     */
    ModelProvider updateProvider(ModelProvider provider);

    /**
     * Delete a model provider by ID (logical delete).
     */
    boolean deleteProvider(Long id);

    /**
     * Get provider by ID.
     */
    ModelProvider getProviderById(Long id);

    /**
     * List all providers, optionally filtered by type.
     */
    List<ModelProvider> listProviders(String type);

    /**
     * List all active providers.
     */
    List<ModelProvider> listActiveProviders();

    // ---- Local Model operations ----

    /**
     * Register a local model under a provider.
     */
    LocalModel addLocalModel(LocalModel localModel);

    /**
     * Update a local model.
     */
    LocalModel updateLocalModel(LocalModel localModel);

    /**
     * Delete a local model by ID (logical delete).
     */
    boolean deleteLocalModel(Long id);

    /**
     * Get local model by ID.
     */
    LocalModel getLocalModelById(Long id);

    /**
     * List all local models for a given provider.
     */
    List<LocalModel> listLocalModelsByProvider(Long providerId);

    /**
     * List all running local models.
     */
    List<LocalModel> listRunningLocalModels();
}
