package com.sc.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Model routing rule entity.
 * Defines how model requests are routed to providers based on tenant, model type, and load balancing.
 */
@Data
@TableName("model_route")
public class ModelRoute implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Tenant ID this route applies to. Null means default/global route. */
    private Long tenantId;

    /** Model type this route handles: CHAT, EMBEDDING, COMPLETION, IMAGE */
    private String modelType;

    /** Route priority (higher number = higher priority) */
    private Integer priority;

    /** Target provider ID */
    private Long providerId;

    /** Load balancing weight (used for weighted round-robin) */
    private Integer weight;

    /** Route status: ACTIVE, INACTIVE */
    private String status;

    /** Optional model name filter: only route requests for this specific model */
    private String modelName;

    /** Route description */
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
