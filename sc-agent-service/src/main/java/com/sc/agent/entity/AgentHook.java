package com.sc.agent.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Agent Hook entity.
 * Defines lifecycle hooks that execute at specific points during agent execution.
 * Supports webhook endpoints and inline script execution.
 */
@Data
@TableName("t_agent_hook")
public class AgentHook implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Associated agent ID */
    private Long agentId;

    /** Hook type: BEFORE_TOOL, AFTER_TOOL, ON_ERROR, ON_COMPLETE */
    private String hookType;

    /** Hook execution target: webhook URL or script content */
    private String endpoint;

    /** Hook script content (for inline script hooks) */
    private String script;

    /** Whether this hook is enabled */
    private Boolean enabled;

    /** Hook priority (lower = higher priority) */
    private Integer priority;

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
