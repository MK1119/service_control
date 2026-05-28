package com.sc.admin.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sc.admin.entity.Tenant;

public interface TenantService extends IService<Tenant> {

    /**
     * Page query tenants
     */
    IPage<Tenant> pageQuery(int page, int size, String name);

    /**
     * Create a new tenant
     */
    Tenant createTenant(Tenant tenant);

    /**
     * Update an existing tenant
     */
    Tenant updateTenant(Tenant tenant);

    /**
     * Delete a tenant by ID
     */
    boolean deleteTenant(Long id);
}
