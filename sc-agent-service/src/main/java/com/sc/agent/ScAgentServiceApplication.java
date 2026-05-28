package com.sc.agent;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Agent Runtime Service.
 * <p>
 * Core Agent runtime implementing AgentScope Java Runtime with:
 * - Agent execution (ReAct / Plan-and-Execute / Multi-Agent patterns)
 * - Tool execution engine (API, DB, File, Code tools)
 * - Conversation memory management with token-aware context window
 * - Hook system for pre/post tool execution callbacks
 * - Streaming support via SSE (Server-Sent Events)
 */
@SpringBootApplication
@ComponentScan(basePackages = {"com.sc.agent", "com.sc.common", "com.sc.model"})
@MapperScan("com.sc.agent.mapper")
@EnableScheduling
public class ScAgentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ScAgentServiceApplication.class, args);
    }
}
