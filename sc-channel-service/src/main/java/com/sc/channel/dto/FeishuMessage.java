package com.sc.channel.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * Feishu message payload DTO.
 * Used for constructing messages to send via the Feishu Open API.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FeishuMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Message receive ID type: open_id, user_id, union_id, email, chat_id */
    @JsonProperty("receive_id_type")
    private String receiveIdType;

    /** Message content as JSON string */
    @JsonProperty("content")
    private String content;

    /** Message type: text, post, interactive, image, file */
    @JsonProperty("msg_type")
    private String msgType;

    /** Create a text message */
    public static FeishuMessage textMessage(String receiveIdType, String text) {
        FeishuMessage message = new FeishuMessage();
        message.setReceiveIdType(receiveIdType);
        message.setMsgType("text");
        message.setContent("{\"text\":\"" + text + "\"}");
        return message;
    }

    /** Create a rich text (post) message */
    public static FeishuMessage postMessage(String receiveIdType, String contentJson) {
        FeishuMessage message = new FeishuMessage();
        message.setReceiveIdType(receiveIdType);
        message.setMsgType("post");
        message.setContent(contentJson);
        return message;
    }

    /** Create an interactive card message */
    public static FeishuMessage cardMessage(String receiveIdType, String cardJson) {
        FeishuMessage message = new FeishuMessage();
        message.setReceiveIdType(receiveIdType);
        message.setMsgType("interactive");
        message.setContent(cardJson);
        return message;
    }

    /**
     * Card element for building interactive messages.
     */
    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CardElement implements Serializable {

        private static final long serialVersionUID = 1L;

        private String tag;
        private String text;

        public static CardElement text(String text) {
            CardElement element = new CardElement();
            element.setTag("plain_text");
            element.setText(text);
            return element;
        }
    }

    /**
     * Interactive card wrapper.
     */
    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class InteractiveCard implements Serializable {

        private static final long serialVersionUID = 1L;

        private String type = "template";

        @JsonProperty("data")
        private CardTemplateData data;

        @Data
        public static class CardTemplateData {
            @JsonProperty("template_id")
            private String templateId;

            @JsonProperty("template_variable")
            private java.util.Map<String, String> templateVariable;
        }
    }

    /**
     * Reply request body.
     */
    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ReplyMessage implements Serializable {

        private static final long serialVersionUID = 1L;

        @JsonProperty("msg_type")
        private String msgType;

        @JsonProperty("content")
        private String content;
    }
}
