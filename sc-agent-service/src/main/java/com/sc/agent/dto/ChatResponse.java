package com.sc.agent.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * Chat response DTO.
 * Returned by the agent after processing a user message.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Session ID */
    private String sessionId;

    /** Message ID */
    private String messageId;

    /** Agent's response content */
    private String content;

    /** Tool calls made during this turn */
    private List<ToolCallInfo> toolCalls;

    /** Whether the agent has finished processing */
    private boolean done;

    /** Error message if something went wrong */
    private String error;

    /**
     * Tool call information.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ToolCallInfo implements Serializable {

        private static final long serialVersionUID = 1L;

        /** Tool name */
        private String toolName;

        /** Tool input arguments (JSON) */
        private String arguments;

        /** Tool execution result */
        private String result;

        /** Whether the tool call was successful */
        private boolean success;
    }
}
