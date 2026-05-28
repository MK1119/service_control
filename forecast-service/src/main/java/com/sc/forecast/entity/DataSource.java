package com.sc.forecast.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Data source entity.
 * Represents an external data connection used by forecast tasks.
 */
@Data
@TableName("data_source")
public class DataSource implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Tenant ID for multi-tenancy */
    private Long tenantId;

    /** Data source name */
    private String name;

    /** Source type: SQL, API, FILE */
    private String sourceType;

    /** Connection configuration as JSON (url, query, headers, file path, etc.) */
    private String connectionConfig;

    /** Data source status: ACTIVE, INACTIVE, ERROR */
    private String status;

    /** Description */
    private String description;

    /** Logical deletion flag */
    @TableLogic
    private Integer deleted;

    /** Create time */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** Update time */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
