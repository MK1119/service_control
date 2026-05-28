package com.sc.channel.service;

import com.sc.channel.dto.FeishuMessage;

/**
 * Feishu Open API integration service.
 * Handles authentication, message sending, reply, and file operations.
 */
public interface FeishuService {

    /**
     * Get a tenant access token for API calls.
     *
     * @return tenant access token string
     */
    String getTenantAccessToken();

    /**
     * Send a text message to a chat or user.
     *
     * @param receiveIdType  ID type: open_id, user_id, chat_id
     * @param receiveId      target ID
     * @param text           message text content
     * @return Feishu API response JSON
     */
    String sendTextMessage(String receiveIdType, String receiveId, String text);

    /**
     * Send a rich text (post) message.
     *
     * @param receiveIdType  ID type
     * @param receiveId      target ID
     * @param contentJson    rich text content JSON
     * @return Feishu API response JSON
     */
    String sendPostMessage(String receiveIdType, String receiveId, String contentJson);

    /**
     * Send an interactive card message.
     *
     * @param receiveIdType  ID type
     * @param receiveId      target ID
     * @param cardJson       card content JSON
     * @return Feishu API response JSON
     */
    String sendCardMessage(String receiveIdType, String receiveId, String cardJson);

    /**
     * Reply to a specific message.
     *
     * @param messageId  the original message ID to reply to
     * @param msgType    reply message type: text, post, interactive
     * @param content    reply content JSON
     * @return Feishu API response JSON
     */
    String replyMessage(String messageId, String msgType, String content);

    /**
     * Download a file from Feishu by file_key.
     *
     * @param fileKey  the file key from Feishu
     * @param fileType file type: opus, mp4, pdf, doc, xls, ppt
     * @return file bytes
     */
    byte[] downloadFile(String fileKey, String fileType);

    /**
     * Upload a file to Feishu.
     *
     * @param fileName  file name with extension
     * @param fileData  file content bytes
     * @param fileType  file type: opus, mp4, pdf, doc, xls, ppt, stream
     * @return the file_key from Feishu
     */
    String uploadFile(String fileName, byte[] fileData, String fileType);
}
