package com.sc.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI model provider entity.
 * Represents a cloud or local model provider configuration (OpenAI, DeepSeek, Tongyi, Ollama, etc.).
 */
@Data
@TableName("model_provider")
public class ModelProvider implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Provider name, e.g. "OpenAI", "DeepSeek", "Tongyi", "Ollama" */
    private String name;

    /** Provider type: CLOUD or LOCAL */
    private String type;

    /** API key for cloud providers (encrypted), empty for local */
    private String apiKey;

    /** Base URL for API calls, e.g. "https://api.openai.com" */
    private String baseUrl;

    /** Default model identifier for this provider */
    private String defaultModel;

    /** Provider status: ACTIVE, INACTIVE, ERROR */
    private String status;

    /** Provider description */
    private String description;

    /** Extra configuration as JSON (timeouts, headers, etc.) */
    private String extraConfig;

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
