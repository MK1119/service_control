package com.sc.knowledge.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Knowledge base entity.
 * A knowledge base groups related documents for RAG retrieval.
 */
@Data
@TableName("t_knowledge_base")
public class KnowledgeBase {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Tenant ID for multi-tenancy */
    private String tenantId;

    /** Knowledge base name */
    private String name;

    /** Description */
    private String description;

    /** Embedding model identifier (e.g., text-embedding-3-small) */
    private String embeddingModel;

    /** Chunk size in tokens for document splitting */
    private Integer chunkSize;

    /** Overlap between adjacent chunks in tokens */
    private Integer chunkOverlap;

    /** Chunking strategy: fixed, sentence */
    private String chunkStrategy;

    /** Status: 0-disabled, 1-enabled */
    private Integer status;

    /** Total document count */
    private Integer documentCount;

    /** Total chunk count */
    private Integer chunkCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
