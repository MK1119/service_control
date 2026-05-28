package com.sc.knowledge.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sc.common.exception.ServiceException;
import com.sc.knowledge.entity.KnowledgeBase;
import com.sc.knowledge.mapper.KnowledgeBaseMapper;
import com.sc.knowledge.service.KnowledgeBaseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeBaseServiceImpl extends ServiceImpl<KnowledgeBaseMapper, KnowledgeBase>
        implements KnowledgeBaseService {

    @Override
    public IPage<KnowledgeBase> pageQuery(int page, int size, String name, String tenantId) {
        LambdaQueryWrapper<KnowledgeBase> wrapper = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(name)) {
            wrapper.like(KnowledgeBase::getName, name);
        }
        if (StrUtil.isNotBlank(tenantId)) {
            wrapper.eq(KnowledgeBase::getTenantId, tenantId);
        }
        wrapper.orderByDesc(KnowledgeBase::getCreatedAt);
        return page(new Page<>(page, size), wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeBase createKnowledgeBase(KnowledgeBase knowledgeBase) {
        // Set defaults
        if (knowledgeBase.getStatus() == null) {
            knowledgeBase.setStatus(1);
        }
        if (knowledgeBase.getChunkSize() == null) {
            knowledgeBase.setChunkSize(512);
        }
        if (knowledgeBase.getChunkOverlap() == null) {
            knowledgeBase.setChunkOverlap(64);
        }
        if (StrUtil.isBlank(knowledgeBase.getChunkStrategy())) {
            knowledgeBase.setChunkStrategy("fixed");
        }
        if (knowledgeBase.getDocumentCount() == null) {
            knowledgeBase.setDocumentCount(0);
        }
        if (knowledgeBase.getChunkCount() == null) {
            knowledgeBase.setChunkCount(0);
        }
        save(knowledgeBase);
        log.info("Created knowledge base: id={}, name={}", knowledgeBase.getId(), knowledgeBase.getName());
        return knowledgeBase;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeBase updateKnowledgeBase(KnowledgeBase knowledgeBase) {
        updateById(knowledgeBase);
        log.info("Updated knowledge base id: {}", knowledgeBase.getId());
        return knowledgeBase;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteKnowledgeBase(Long id) {
        boolean result = removeById(id);
        log.info("Deleted knowledge base id: {}, success: {}", id, result);
        return result;
    }

    @Override
    public KnowledgeBase getDetail(Long id) {
        KnowledgeBase kb = getById(id);
        if (kb == null) {
            throw new ServiceException(404, "Knowledge base not found: " + id);
        }
        // Update document and chunk counts from actual data
        kb.setDocumentCount(baseMapper.countDocuments(id));
        kb.setChunkCount(baseMapper.sumChunkCount(id));
        return kb;
    }
}
