package com.sc.channel.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Feishu (Lark) application configuration properties.
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "feishu")
public class FeishuConfig {

    /** Feishu app ID */
    private String appId;

    /** Feishu app secret */
    private String appSecret;

    /** Verification token for webhook URL verification */
    private String verificationToken;

    /** Encryption key for event body decryption */
    private String encryptKey;

    /** Feishu Open API base URL */
    private String apiBaseUrl = "https://open.feishu.cn/open-apis";

    /** Token expire seconds */
    private int tokenExpireSeconds = 7200;
}
