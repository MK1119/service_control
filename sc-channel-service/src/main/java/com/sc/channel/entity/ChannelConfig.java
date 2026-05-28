package com.sc.channel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Channel configuration entity.
 * Stores integration credentials and settings for each messaging channel.
 */
@Data
@TableName("t_channel_config")
public class ChannelConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Primary key */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** Tenant ID for multi-tenancy */
    private Long tenantId;

    /** Channel type: FEISHU, WECHAT, DINGTALK */
    private String channelType;

    /** App ID for the channel */
    private String appId;

    /** App secret for the channel */
    private String appSecret;

    /** Webhook callback URL */
    private String webhookUrl;

    /** Channel status: 0=disabled, 1=enabled */
    private Integer status;

    /** Additional channel-specific config (JSON) */
    private String config;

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
