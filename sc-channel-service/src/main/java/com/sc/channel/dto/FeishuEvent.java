package com.sc.channel.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.Map;

/**
 * Feishu webhook event DTO.
 * Maps the top-level structure of events sent by Feishu to the webhook endpoint.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class FeishuEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Event schema version */
    @JsonProperty("schema")
    private String schema;

    /** Event header containing type, token, etc. */
    @JsonProperty("header")
    private EventHeader header;

    /** Event type identifier (e.g., im.message.receive_v1) */
    @JsonProperty("event")
    private Map<String, Object> event;

    /** UUID for URL verification challenge */
    @JsonProperty("uuid")
    private String uuid;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class EventHeader implements Serializable {

        private static final long serialVersionUID = 1L;

        @JsonProperty("event_id")
        private String eventId;

        @JsonProperty("event_type")
        private String eventType;

        @JsonProperty("create_time")
        private String createTime;

        @JsonProperty("token")
        private String token;

        @JsonProperty("app_id")
        private String appId;

        @JsonProperty("tenant_key")
        private String tenantKey;
    }
}
