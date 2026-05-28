package com.sc.knowledge.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Document chunk entity stored in PostgreSQL with pgvector.
 * Each chunk has an embedding vector for similarity search.
 */
@Data
@TableName("t_document_chunk")
public class DocumentChunk {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Reference to the source document */
    private Long documentId;

    /** Reference to the parent knowledge base */
    private Long knowledgeBaseId;

    /** Tenant ID for multi-tenancy */
    private String tenantId;

    /** Chunk text content */
    private String content;

    /** Token count of this chunk */
    private Integer tokenCount;

    /** Order of this chunk within the document */
    private Integer chunkIndex;

    /** Embedding vector stored as string (pgvector format: [0.1,0.2,...]) */
    private String embedding;

    /** Additional metadata as JSON string */
    private String metadata;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableLogic
    private Integer deleted;
}
