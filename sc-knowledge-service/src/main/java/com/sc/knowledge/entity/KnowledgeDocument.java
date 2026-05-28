package com.sc.knowledge.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Document entity within a knowledge base.
 * Tracks uploaded documents and their processing status.
 */
@Data
@TableName("t_knowledge_document")
public class KnowledgeDocument {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Reference to the parent knowledge base */
    private Long knowledgeBaseId;

    /** Tenant ID for multi-tenancy */
    private String tenantId;

    /** Document name / filename */
    private String name;

    /** File type: PDF, TXT, MD, DOCX, HTML */
    private String fileType;

    /** Storage URL or path of the original file */
    private String fileUrl;

    /** File size in bytes */
    private Long fileSize;

    /** Number of chunks created from this document */
    private Integer chunkCount;

    /** Number of tokens in the full document */
    private Integer tokenCount;

    /** Processing status: PROCESSING, READY, FAILED */
    private String status;

    /** Error message if processing failed */
    private String errorMessage;

    /** Chunking strategy used for this document */
    private String chunkStrategy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
