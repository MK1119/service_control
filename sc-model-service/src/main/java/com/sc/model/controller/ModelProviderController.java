package com.sc.model.controller;

import com.sc.common.core.domain.R;
import com.sc.model.entity.LocalModel;
import com.sc.model.entity.ModelProvider;
import com.sc.model.entity.ModelRoute;
import com.sc.model.mapper.ModelRouteMapper;
import com.sc.model.service.ConnectivityChecker;
import com.sc.model.service.ModelProviderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST API for managing model providers, local models, and routes.
 */
@RestController
@RequestMapping("/api/model/provider")
@RequiredArgsConstructor
public class ModelProviderController {

    private final ModelProviderService providerService;
    private final ConnectivityChecker connectivityChecker;
    private final ModelRouteMapper routeMapper;

    // ---- Provider CRUD ----

    @PostMapping
    public R<ModelProvider> addProvider(@RequestBody ModelProvider provider) {
        return R.success(providerService.addProvider(provider));
    }

    @PutMapping
    public R<ModelProvider> updateProvider(@RequestBody ModelProvider provider) {
        return R.success(providerService.updateProvider(provider));
    }

    @DeleteMapping("/{id}")
    public R<Boolean> deleteProvider(@PathVariable Long id) {
        return R.success(providerService.deleteProvider(id));
    }

    @GetMapping("/{id}")
    public R<ModelProvider> getProvider(@PathVariable Long id) {
        return R.success(providerService.getProviderById(id));
    }

    @GetMapping("/list")
    public R<List<ModelProvider>> listProviders(@RequestParam(required = false) String type) {
        return R.success(providerService.listProviders(type));
    }

    // ---- Local Model CRUD ----

    @PostMapping("/local")
    public R<LocalModel> addLocalModel(@RequestBody LocalModel localModel) {
        return R.success(providerService.addLocalModel(localModel));
    }

    @PutMapping("/local")
    public R<LocalModel> updateLocalModel(@RequestBody LocalModel localModel) {
        return R.success(providerService.updateLocalModel(localModel));
    }

    @DeleteMapping("/local/{id}")
    public R<Boolean> deleteLocalModel(@PathVariable Long id) {
        return R.success(providerService.deleteLocalModel(id));
    }

    @GetMapping("/local/{id}")
    public R<LocalModel> getLocalModel(@PathVariable Long id) {
        return R.success(providerService.getLocalModelById(id));
    }

    @GetMapping("/local/list")
    public R<List<LocalModel>> listLocalModels(@RequestParam Long providerId) {
        return R.success(providerService.listLocalModelsByProvider(providerId));
    }

    // ---- Route CRUD ----

    @PostMapping("/route")
    public R<ModelRoute> addRoute(@RequestBody ModelRoute route) {
        routeMapper.insert(route);
        return R.success(route);
    }

    @PutMapping("/route")
    public R<ModelRoute> updateRoute(@RequestBody ModelRoute route) {
        routeMapper.updateById(route);
        return R.success(route);
    }

    @DeleteMapping("/route/{id}")
    public R<Boolean> deleteRoute(@PathVariable Long id) {
        routeMapper.deleteById(id);
        return R.success(true);
    }

    @GetMapping("/route/list")
    public R<List<ModelRoute>> listRoutes(
            @RequestParam(required = false) Long tenantId,
            @RequestParam(required = false) String modelType) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ModelRoute> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        if (tenantId != null) {
            wrapper.eq(ModelRoute::getTenantId, tenantId);
        }
        if (modelType != null) {
            wrapper.eq(ModelRoute::getModelType, modelType);
        }
        wrapper.orderByDesc(ModelRoute::getPriority);
        return R.success(routeMapper.selectList(wrapper));
    }

    // ---- Health Check ----

    @PostMapping("/health-check")
    public R<Map<Long, Boolean>> triggerHealthCheck() {
        return R.success(connectivityChecker.checkAllProviders());
    }

    @GetMapping("/health-check/{providerId}")
    public R<Boolean> checkProviderHealth(@PathVariable Long providerId) {
        ModelProvider provider = providerService.getProviderById(providerId);
        if (provider == null) {
            return R.error("Provider not found");
        }
        return R.success(connectivityChecker.checkProvider(provider));
    }

    @GetMapping("/health-check/{providerId}/models")
    public R<List<String>> listRemoteModels(@PathVariable Long providerId) {
        ModelProvider provider = providerService.getProviderById(providerId);
        if (provider == null) {
            return R.error("Provider not found");
        }
        return R.success(connectivityChecker.listRemoteModels(provider));
    }
}
