package com.sc.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Local model entity.
 * Represents a locally deployed model (e.g., via Ollama, vLLM, or custom inference server).
 */
@Data
@TableName("local_model")
public class LocalModel implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Associated provider ID (should be a LOCAL type provider) */
    private Long providerId;

    /** Model name, e.g. "llama3", "qwen7b" */
    private String name;

    /** Model endpoint path, e.g. "/api/generate" or "/v1/chat/completions" */
    private String endpoint;

    /** Model status: RUNNING, STOPPED, ERROR, LOADING */
    private String status;

    /** Maximum concurrent requests for this model instance */
    private Integer maxConcurrent;

    /** Current active requests count */
    private Integer activeRequests;

    /** GPU memory usage in MB */
    private Integer gpuMemoryMb;

    /** Model parameters size label, e.g. "7B", "13B", "70B" */
    private String paramSize;

    /** Model description */
    private String description;

    /** Logical deletion flag */
    @TableLogic
    private Integer deleted;

    /** Create time */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** Update time */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
