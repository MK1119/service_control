package com.sc.model.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sc.model.entity.LocalModel;
import com.sc.model.entity.ModelProvider;
import com.sc.model.mapper.LocalModelMapper;
import com.sc.model.mapper.ModelProviderMapper;
import com.sc.model.service.ModelProviderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Implementation of ModelProviderService.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModelProviderServiceImpl extends ServiceImpl<ModelProviderMapper, ModelProvider>
        implements ModelProviderService {

    private final LocalModelMapper localModelMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ModelProvider addProvider(ModelProvider provider) {
        if (provider.getStatus() == null) {
            provider.setStatus("ACTIVE");
        }
        save(provider);
        log.info("Added model provider: id={}, name={}, type={}", provider.getId(), provider.getName(), provider.getType());
        return provider;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ModelProvider updateProvider(ModelProvider provider) {
        updateById(provider);
        log.info("Updated model provider: id={}", provider.getId());
        return provider;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteProvider(Long id) {
        boolean result = removeById(id);
        log.info("Deleted model provider: id={}, success={}", id, result);
        return result;
    }

    @Override
    public ModelProvider getProviderById(Long id) {
        return getById(id);
    }

    @Override
    public List<ModelProvider> listProviders(String type) {
        LambdaQueryWrapper<ModelProvider> wrapper = new LambdaQueryWrapper<>();
        if (type != null && !type.isEmpty()) {
            wrapper.eq(ModelProvider::getType, type);
        }
        wrapper.orderByDesc(ModelProvider::getId);
        return list(wrapper);
    }

    @Override
    public List<ModelProvider> listActiveProviders() {
        LambdaQueryWrapper<ModelProvider> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ModelProvider::getStatus, "ACTIVE");
        return list(wrapper);
    }

    // ---- Local Model operations ----

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LocalModel addLocalModel(LocalModel localModel) {
        if (localModel.getStatus() == null) {
            localModel.setStatus("STOPPED");
        }
        if (localModel.getMaxConcurrent() == null) {
            localModel.setMaxConcurrent(5);
        }
        if (localModel.getActiveRequests() == null) {
            localModel.setActiveRequests(0);
        }
        localModelMapper.insert(localModel);
        log.info("Added local model: id={}, name={}, providerId={}",
                localModel.getId(), localModel.getName(), localModel.getProviderId());
        return localModel;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LocalModel updateLocalModel(LocalModel localModel) {
        localModelMapper.updateById(localModel);
        log.info("Updated local model: id={}", localModel.getId());
        return localModel;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteLocalModel(Long id) {
        int result = localModelMapper.deleteById(id);
        log.info("Deleted local model: id={}, rows={}", id, result);
        return result > 0;
    }

    @Override
    public LocalModel getLocalModelById(Long id) {
        return localModelMapper.selectById(id);
    }

    @Override
    public List<LocalModel> listLocalModelsByProvider(Long providerId) {
        LambdaQueryWrapper<LocalModel> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LocalModel::getProviderId, providerId);
        wrapper.orderByAsc(LocalModel::getName);
        return localModelMapper.selectList(wrapper);
    }

    @Override
    public List<LocalModel> listRunningLocalModels() {
        LambdaQueryWrapper<LocalModel> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LocalModel::getStatus, "RUNNING");
        return localModelMapper.selectList(wrapper);
    }
}
