package com.sc.admin.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sc.admin.entity.AgentConfig;
import com.sc.admin.mapper.AgentConfigMapper;
import com.sc.admin.service.AgentConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentConfigServiceImpl extends ServiceImpl<AgentConfigMapper, AgentConfig> implements AgentConfigService {

    @Override
    public IPage<AgentConfig> pageQuery(Long tenantId, int page, int size, String name) {
        LambdaQueryWrapper<AgentConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AgentConfig::getTenantId, tenantId);
        if (StrUtil.isNotBlank(name)) {
            wrapper.like(AgentConfig::getName, name);
        }
        wrapper.orderByDesc(AgentConfig::getCreatedAt);
        return page(new Page<>(page, size), wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentConfig createConfig(AgentConfig config) {
        save(config);
        log.info("Created agent config: {} for tenant: {}", config.getName(), config.getTenantId());
        return config;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentConfig updateConfig(AgentConfig config) {
        updateById(config);
        log.info("Updated agent config id: {}", config.getId());
        return config;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteConfig(Long id) {
        boolean result = removeById(id);
        log.info("Deleted agent config id: {}, success: {}", id, result);
        return result;
    }

    @Override
    public AgentConfig getByTenantAndName(Long tenantId, String name) {
        LambdaQueryWrapper<AgentConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AgentConfig::getTenantId, tenantId)
                .eq(AgentConfig::getName, name);
        return getOne(wrapper);
    }
}
