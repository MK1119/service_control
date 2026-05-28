package com.sc.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_sys_user")
public class SysUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Tenant ID */
    private Long tenantId;

    /** Login username */
    private String username;

    /** Encrypted password */
    private String password;

    /** Display nickname */
    private String nickname;

    /** Email address */
    private String email;

    /** Phone number */
    private String phone;

    /** Status: 0-disabled, 1-enabled */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
