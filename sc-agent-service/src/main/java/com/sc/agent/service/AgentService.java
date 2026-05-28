package com.sc.agent.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sc.agent.entity.Agent;
import com.sc.agent.entity.AgentSession;

import java.util.List;

/**
 * Agent CRUD service interface.
 * Provides agent management, session management, and agent configuration operations.
 */
public interface AgentService extends IService<Agent> {

    /**
     * Page query agents within a tenant.
     */
    IPage<Agent> pageQuery(Long tenantId, int page, int size, String name);

    /**
     * Create a new agent.
     */
    Agent createAgent(Agent agent);

    /**
     * Update an existing agent.
     */
    Agent updateAgent(Agent agent);

    /**
     * Delete an agent by ID.
     */
    boolean deleteAgent(Long id);

    /**
     * Get agent with its tools loaded.
     */
    Agent getAgentWithTools(Long agentId);

    /**
     * Create or resume a session for an agent.
     */
    AgentSession createSession(Long agentId, Long tenantId, Long userId);

    /**
     * Get session by session UUID.
     */
    AgentSession getSession(String sessionId);

    /**
     * Close a session.
     */
    void closeSession(String sessionId);

    /**
     * List sessions for a user within a tenant.
     */
    List<AgentSession> listSessions(Long tenantId, Long userId, Long agentId);
}
