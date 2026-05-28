package com.sc.agent.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Agent Tool entity.
 * Represents a tool that an agent can invoke during execution.
 * Tools can be API endpoints, database queries, file operations, or code execution.
 */
@Data
@TableName("t_agent_tool")
public class AgentTool implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Associated agent ID */
    private Long agentId;

    /** Tool name (unique within agent) */
    private String name;

    /** Tool description (used by LLM to decide when to call this tool) */
    private String description;

    /** Tool type: API, DB, FILE, CODE */
    private String toolType;

    /** Tool configuration as JSON (endpoints, SQL templates, file paths, code snippets) */
    private String config;

    /** Whether this tool is enabled */
    private Boolean enabled;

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
