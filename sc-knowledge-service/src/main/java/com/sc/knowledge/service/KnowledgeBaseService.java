package com.sc.knowledge.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sc.knowledge.entity.KnowledgeBase;

/**
 * Knowledge base CRUD operations.
 */
public interface KnowledgeBaseService extends IService<KnowledgeBase> {

    /**
     * Page query knowledge bases with optional name filter.
     */
    IPage<KnowledgeBase> pageQuery(int page, int size, String name, String tenantId);

    /**
     * Create a new knowledge base.
     */
    KnowledgeBase createKnowledgeBase(KnowledgeBase knowledgeBase);

    /**
     * Update an existing knowledge base.
     */
    KnowledgeBase updateKnowledgeBase(KnowledgeBase knowledgeBase);

    /**
     * Delete a knowledge base and its associated data.
     */
    boolean deleteKnowledgeBase(Long id);

    /**
     * Get a knowledge base by ID with updated document/chunk counts.
     */
    KnowledgeBase getDetail(Long id);
}
