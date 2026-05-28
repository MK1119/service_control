package com.sc.channel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Deduplication record entity.
 * Used for persistent deduplication alongside Redis-based fast dedup.
 */
@Data
@TableName("t_deduplication_record")
public class DeduplicationRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Primary key */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** Original message ID from the channel */
    private String messageId;

    /** Hash of the event payload for content-based dedup */
    private String eventHash;

    /** Expiration time for the dedup record */
    private LocalDateTime expireAt;

    /** Create time */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** Logical delete flag */
    @TableLogic
    private Integer deleted;
}
