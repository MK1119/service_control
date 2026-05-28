package com.sc.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_agent_config")
public class AgentConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Tenant ID */
    private Long tenantId;

    /** Agent configuration name */
    private String name;

    /** Description */
    private String description;

    /** Associated model ID */
    private Long modelId;

    /** System prompt template */
    private String systemPrompt;

    /** Temperature for sampling */
    private BigDecimal temperature;

    /** Maximum token count */
    private Integer maxTokens;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
