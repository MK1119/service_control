package com.sc.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_sys_menu")
public class SysMenu {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Parent menu ID, 0 for root */
    private Long parentId;

    /** Menu name */
    private String name;

    /** Permission identifier, e.g. user:list */
    private String permission;

    /** Type: 0-directory, 1-menu, 2-button */
    private Integer type;

    /** Route path */
    private String path;

    /** Icon name */
    private String icon;

    /** Sort order */
    private Integer sortOrder;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
