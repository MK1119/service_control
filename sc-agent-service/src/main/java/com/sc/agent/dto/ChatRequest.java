package com.sc.agent.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * Chat request DTO.
 * Sent by clients to interact with an agent.
 */
@Data
public class ChatRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Agent ID to interact with */
    private Long agentId;

    /** Session ID (null for new session) */
    private String sessionId;

    /** User message content */
    private String message;

    /** Whether to stream the response via SSE */
    private boolean stream;

    /** Tenant ID */
    private Long tenantId;

    /** User ID */
    private Long userId;
}
