package com.sc.agent.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Agent Session entity.
 * Tracks user interaction sessions with an agent.
 * Each session maintains its own conversation history and context.
 */
@Data
@TableName("t_agent_session")
public class AgentSession implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Session UUID */
    private String sessionId;

    /** Associated agent ID */
    private Long agentId;

    /** Tenant ID */
    private Long tenantId;

    /** User ID */
    private Long userId;

    /** Session status: ACTIVE, CLOSED */
    private String status;

    /** Session title (auto-generated from first message) */
    private String title;

    /** Logical deletion flag */
    @TableLogic
    private Integer deleted;

    /** Create time */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** Last active time */
    private LocalDateTime lastActiveTime;
}
