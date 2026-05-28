package com.sc.agent.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sc.agent.entity.Agent;
import com.sc.agent.entity.AgentSession;
import com.sc.agent.mapper.AgentMapper;
import com.sc.agent.mapper.AgentSessionMapper;
import com.sc.agent.service.AgentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Agent CRUD service implementation.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentServiceImpl extends ServiceImpl<AgentMapper, Agent> implements AgentService {

    private final AgentSessionMapper sessionMapper;

    @Override
    public IPage<Agent> pageQuery(Long tenantId, int page, int size, String name) {
        LambdaQueryWrapper<Agent> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Agent::getTenantId, tenantId);
        if (StrUtil.isNotBlank(name)) {
            wrapper.like(Agent::getName, name);
        }
        wrapper.eq(Agent::getStatus, "ACTIVE");
        wrapper.orderByDesc(Agent::getCreateTime);
        return page(new Page<>(page, size), wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Agent createAgent(Agent agent) {
        if (agent.getStatus() == null) {
            agent.setStatus("ACTIVE");
        }
        if (agent.getAgentType() == null) {
            agent.setAgentType("REACT");
        }
        save(agent);
        log.info("Created agent: {} for tenant: {}", agent.getName(), agent.getTenantId());
        return agent;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Agent updateAgent(Agent agent) {
        updateById(agent);
        log.info("Updated agent id: {}", agent.getId());
        return agent;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteAgent(Long id) {
        boolean result = removeById(id);
        log.info("Deleted agent id: {}, success: {}", id, result);
        return result;
    }

    @Override
    public Agent getAgentWithTools(Long agentId) {
        return getById(agentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentSession createSession(Long agentId, Long tenantId, Long userId) {
        AgentSession session = new AgentSession();
        session.setSessionId(IdUtil.fastSimpleUUID());
        session.setAgentId(agentId);
        session.setTenantId(tenantId);
        session.setUserId(userId);
        session.setStatus("ACTIVE");
        session.setCreateTime(LocalDateTime.now());
        session.setLastActiveTime(LocalDateTime.now());
        sessionMapper.insert(session);
        log.info("Created session: {} for agent: {}, user: {}", session.getSessionId(), agentId, userId);
        return session;
    }

    @Override
    public AgentSession getSession(String sessionId) {
        LambdaQueryWrapper<AgentSession> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AgentSession::getSessionId, sessionId);
        return sessionMapper.selectOne(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closeSession(String sessionId) {
        AgentSession session = getSession(sessionId);
        if (session != null) {
            session.setStatus("CLOSED");
            session.setLastActiveTime(LocalDateTime.now());
            sessionMapper.updateById(session);
            log.info("Closed session: {}", sessionId);
        }
    }

    @Override
    public List<AgentSession> listSessions(Long tenantId, Long userId, Long agentId) {
        LambdaQueryWrapper<AgentSession> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AgentSession::getTenantId, tenantId);
        if (userId != null) {
            wrapper.eq(AgentSession::getUserId, userId);
        }
        if (agentId != null) {
            wrapper.eq(AgentSession::getAgentId, agentId);
        }
        wrapper.eq(AgentSession::getStatus, "ACTIVE");
        wrapper.orderByDesc(AgentSession::getLastActiveTime);
        return sessionMapper.selectList(wrapper);
    }
}
