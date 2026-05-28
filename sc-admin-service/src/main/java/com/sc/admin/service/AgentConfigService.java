package com.sc.admin.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sc.admin.entity.AgentConfig;

public interface AgentConfigService extends IService<AgentConfig> {

    /**
     * Page query agent configurations within a tenant
     */
    IPage<AgentConfig> pageQuery(Long tenantId, int page, int size, String name);

    /**
     * Create a new agent configuration
     */
    AgentConfig createConfig(AgentConfig config);

    /**
     * Update an existing agent configuration
     */
    AgentConfig updateConfig(AgentConfig config);

    /**
     * Delete an agent configuration by ID
     */
    boolean deleteConfig(Long id);

    /**
     * Get agent configuration by tenant and name
     */
    AgentConfig getByTenantAndName(Long tenantId, String name);
}
