package com.sc.channel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Message record entity.
 * Tracks all inbound and outbound messages through channel integrations.
 */
@Data
@TableName("t_message_record")
public class MessageRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Primary key */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** Channel config ID reference */
    private Long channelConfigId;

    /** Message ID from the external channel (e.g., Feishu message_id) */
    private String messageId;

    /** Sender's user ID */
    private String senderId;

    /** Message content (text, JSON for rich content) */
    private String content;

    /** Message type: TEXT, IMAGE, CARD */
    private String messageType;

    /** Direction: IN (inbound from user), OUT (outbound to user) */
    private String direction;

    /** Processing status: PENDING, SENT, FAILED */
    private Integer status;

    /** Create time */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** Update time */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** Logical delete flag */
    @TableLogic
    private Integer deleted;
}
