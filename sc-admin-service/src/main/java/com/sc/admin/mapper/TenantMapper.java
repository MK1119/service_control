package com.sc.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sc.admin.entity.Tenant;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TenantMapper extends BaseMapper<Tenant> {
}
