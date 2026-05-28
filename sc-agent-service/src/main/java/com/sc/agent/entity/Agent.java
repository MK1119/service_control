package com.sc.agent.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Agent entity.
 * Represents an AI agent configuration with its runtime parameters.
 */
@Data
@TableName("t_agent")
public class Agent implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Tenant ID */
    private Long tenantId;

    /** Agent name */
    private String name;

    /** Agent description */
    private String description;

    /** Agent type: REACT, PLAN_AND_EXECUTE, MULTI_AGENT */
    private String agentType;

    /** Associated model ID (references sc-model-service) */
    private Long modelId;

    /** System prompt for the agent */
    private String systemPrompt;

    /** Temperature for LLM sampling */
    private BigDecimal temperature;

    /** Maximum tokens for LLM response */
    private Integer maxTokens;

    /** Maximum iterations for the agent loop */
    private Integer maxIterations;

    /** Agent status: ACTIVE, INACTIVE */
    private String status;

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
