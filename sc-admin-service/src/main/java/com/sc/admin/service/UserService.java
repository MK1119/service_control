package com.sc.admin.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sc.admin.entity.SysUser;

import java.util.List;

public interface UserService extends IService<SysUser> {

    /**
     * Page query users within a tenant
     */
    IPage<SysUser> pageQuery(Long tenantId, int page, int size, String keyword);

    /**
     * Create a new user
     */
    SysUser createUser(SysUser user);

    /**
     * Update an existing user
     */
    SysUser updateUser(SysUser user);

    /**
     * Delete a user by ID
     */
    boolean deleteUser(Long id);

    /**
     * Assign roles to a user
     *
     * @param userId  user ID
     * @param roleIds list of role IDs to assign
     */
    void assignRoles(Long userId, List<Long> roleIds);

    /**
     * Get role IDs assigned to a user
     */
    List<Long> getUserRoleIds(Long userId);
}
