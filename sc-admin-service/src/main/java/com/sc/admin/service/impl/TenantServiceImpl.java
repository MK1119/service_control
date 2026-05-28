package com.sc.admin.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sc.admin.entity.Tenant;
import com.sc.admin.mapper.TenantMapper;
import com.sc.admin.service.TenantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantServiceImpl extends ServiceImpl<TenantMapper, Tenant> implements TenantService {

    @Override
    public IPage<Tenant> pageQuery(int page, int size, String name) {
        LambdaQueryWrapper<Tenant> wrapper = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(name)) {
            wrapper.like(Tenant::getName, name);
        }
        wrapper.orderByDesc(Tenant::getCreatedAt);
        return page(new Page<>(page, size), wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Tenant createTenant(Tenant tenant) {
        tenant.setStatus(1);
        save(tenant);
        log.info("Created tenant: {}", tenant.getName());
        return tenant;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Tenant updateTenant(Tenant tenant) {
        updateById(tenant);
        log.info("Updated tenant id: {}", tenant.getId());
        return tenant;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteTenant(Long id) {
        boolean result = removeById(id);
        log.info("Deleted tenant id: {}, success: {}", id, result);
        return result;
    }
}
