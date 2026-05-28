package com.sc.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_sys_role")
public class SysRole {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Tenant ID */
    private Long tenantId;

    /** Role name */
    private String name;

    /** Unique role code */
    private String code;

    /** Role description */
    private String description;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
