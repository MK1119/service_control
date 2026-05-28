package com.sc.agent.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Agent Memory entity.
 * Stores conversation history entries for an agent session.
 * Used for context window management and conversation continuity.
 */
@Data
@TableName("t_agent_memory")
public class AgentMemory implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Associated agent ID */
    private Long agentId;

    /** Session ID */
    private String sessionId;

    /** Message role: USER, ASSISTANT, SYSTEM, TOOL */
    private String role;

    /** Message content */
    private String content;

    /** Tool call details (JSON) - for tool call/result messages */
    private String toolCalls;

    /** Approximate token count of the content */
    private Integer tokenCount;

    /** Logical deletion flag */
    @TableLogic
    private Integer deleted;

    /** Create time */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
