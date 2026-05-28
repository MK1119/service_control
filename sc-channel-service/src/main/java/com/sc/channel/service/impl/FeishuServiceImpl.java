package com.sc.channel.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sc.channel.config.FeishuConfig;
import com.sc.channel.dto.FeishuMessage;
import com.sc.channel.service.FeishuService;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.client5.http.classic.methods.*;
import org.apache.hc.client5.http.entity.mime.HttpMultipartMode;
import org.apache.hc.client5.http.entity.mime.MultipartEntityBuilder;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Feishu Open API integration implementation.
 * Handles authentication, message sending, and file operations.
 */
@Slf4j
@Service
public class FeishuServiceImpl implements FeishuService {

    private static final String TENANT_ACCESS_TOKEN_KEY = "feishu:tenant_access_token";
    private static final String TOKEN_URL_TEMPLATE = "%s/auth/v3/tenant_access_token/internal";
    private static final String SEND_MESSAGE_URL_TEMPLATE = "%s/im/v1/messages?receive_id_type=%s";
    private static final String REPLY_MESSAGE_URL_TEMPLATE = "%s/im/v1/messages/%s/reply";
    private static final String DOWNLOAD_FILE_URL_TEMPLATE = "%s/im/v1/messages/%s/resources/%s?type=%s";
    private static final String UPLOAD_FILE_URL_TEMPLATE = "%s/im/v1/files";

    private final FeishuConfig feishuConfig;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate stringRedisTemplate;

    public FeishuServiceImpl(FeishuConfig feishuConfig,
                             ObjectMapper objectMapper,
                             StringRedisTemplate stringRedisTemplate) {
        this.feishuConfig = feishuConfig;
        this.objectMapper = objectMapper;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public String getTenantAccessToken() {
        // Check cache first
        String cachedToken = stringRedisTemplate.opsForValue().get(TENANT_ACCESS_TOKEN_KEY);
        if (cachedToken != null) {
            return cachedToken;
        }

        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            String url = String.format(TOKEN_URL_TEMPLATE, feishuConfig.getApiBaseUrl());

            Map<String, String> body = Map.of(
                    "app_id", feishuConfig.getAppId(),
                    "app_secret", feishuConfig.getAppSecret()
            );

            HttpPost post = new HttpPost(url);
            post.setHeader("Content-Type", "application/json; charset=utf-8");
            post.setEntity(new StringEntity(objectMapper.writeValueAsString(body), StandardCharsets.UTF_8));

            String responseBody = httpClient.execute(post, response ->
                    EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8));

            JsonNode jsonNode = objectMapper.readTree(responseBody);
            int code = jsonNode.path("code").asInt();
            if (code != 0) {
                log.error("Failed to get tenant access token: {}", responseBody);
                throw new RuntimeException("Failed to get tenant access token: " + jsonNode.path("msg").asText());
            }

            String token = jsonNode.path("tenant_access_token").asText();
            long expire = jsonNode.path("expire").asLong(feishuConfig.getTokenExpireSeconds());

            // Cache with a buffer of 300 seconds before actual expiry
            stringRedisTemplate.opsForValue().set(TENANT_ACCESS_TOKEN_KEY, token, expire - 300, TimeUnit.SECONDS);

            log.debug("Obtained new tenant access token, expires in {}s", expire);
            return token;
        } catch (Exception e) {
            log.error("Error getting tenant access token", e);
            throw new RuntimeException("Failed to obtain tenant access token", e);
        }
    }

    @Override
    public String sendTextMessage(String receiveIdType, String receiveId, String text) {
        FeishuMessage message = FeishuMessage.textMessage(receiveIdType, text);
        return sendMessage(receiveId, message);
    }

    @Override
    public String sendPostMessage(String receiveIdType, String receiveId, String contentJson) {
        FeishuMessage message = FeishuMessage.postMessage(receiveIdType, contentJson);
        return sendMessage(receiveId, message);
    }

    @Override
    public String sendCardMessage(String receiveIdType, String receiveId, String cardJson) {
        FeishuMessage message = FeishuMessage.cardMessage(receiveIdType, cardJson);
        return sendMessage(receiveId, message);
    }

    @Override
    public String replyMessage(String messageId, String msgType, String content) {
        String token = getTenantAccessToken();
        String url = String.format(REPLY_MESSAGE_URL_TEMPLATE, feishuConfig.getApiBaseUrl(), messageId);

        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            FeishuMessage.ReplyMessage replyBody = new FeishuMessage.ReplyMessage();
            replyBody.setMsgType(msgType);
            replyBody.setContent(content);

            HttpPost post = new HttpPost(url);
            post.setHeader("Content-Type", "application/json; charset=utf-8");
            post.setHeader("Authorization", "Bearer " + token);
            post.setEntity(new StringEntity(objectMapper.writeValueAsString(replyBody), StandardCharsets.UTF_8));

            String responseBody = httpClient.execute(post, response ->
                    EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8));

            log.debug("Reply message response: {}", responseBody);
            return responseBody;
        } catch (Exception e) {
            log.error("Error replying to message {}", messageId, e);
            throw new RuntimeException("Failed to reply to message", e);
        }
    }

    @Override
    public byte[] downloadFile(String fileKey, String fileType) {
        String token = getTenantAccessToken();
        String url = String.format(DOWNLOAD_FILE_URL_TEMPLATE, feishuConfig.getApiBaseUrl(), fileKey, fileKey, fileType);

        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpGet get = new HttpGet(url);
            get.setHeader("Authorization", "Bearer " + token);

            return httpClient.execute(get, response ->
                    EntityUtils.toByteArray(response.getEntity()));
        } catch (Exception e) {
            log.error("Error downloading file {}", fileKey, e);
            throw new RuntimeException("Failed to download file", e);
        }
    }

    @Override
    public String uploadFile(String fileName, byte[] fileData, String fileType) {
        String token = getTenantAccessToken();
        String url = String.format(UPLOAD_FILE_URL_TEMPLATE, feishuConfig.getApiBaseUrl());

        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpPost post = new HttpPost(url);
            post.setHeader("Authorization", "Bearer " + token);

            // Build multipart form data
            MultipartEntityBuilder multipartBuilder = MultipartEntityBuilder.create()
                    .setMode(HttpMultipartMode.STRICT)
                    .addTextBody("file_type", fileType)
                    .addTextBody("file_name", fileName)
                    .addBinaryBody("file", fileData,
                            ContentType.APPLICATION_OCTET_STREAM, fileName);

            post.setEntity(multipartBuilder.build());

            String responseBody = httpClient.execute(post, response ->
                    EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8));

            JsonNode jsonNode = objectMapper.readTree(responseBody);
            if (jsonNode.path("code").asInt() != 0) {
                log.error("Failed to upload file: {}", responseBody);
                throw new RuntimeException("Failed to upload file: " + jsonNode.path("msg").asText());
            }

            return jsonNode.path("data").path("file_key").asText();
        } catch (Exception e) {
            log.error("Error uploading file {}", fileName, e);
            throw new RuntimeException("Failed to upload file", e);
        }
    }

    /**
     * Internal method to send a message via Feishu API.
     */
    private String sendMessage(String receiveId, FeishuMessage message) {
        String token = getTenantAccessToken();
        String url = String.format(SEND_MESSAGE_URL_TEMPLATE, feishuConfig.getApiBaseUrl(), message.getReceiveIdType());

        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            Map<String, Object> body = Map.of(
                    "receive_id", receiveId,
                    "msg_type", message.getMsgType(),
                    "content", message.getContent()
            );

            HttpPost post = new HttpPost(url);
            post.setHeader("Content-Type", "application/json; charset=utf-8");
            post.setHeader("Authorization", "Bearer " + token);
            post.setEntity(new StringEntity(objectMapper.writeValueAsString(body), StandardCharsets.UTF_8));

            String responseBody = httpClient.execute(post, response ->
                    EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8));

            JsonNode jsonNode = objectMapper.readTree(responseBody);
            if (jsonNode.path("code").asInt() != 0) {
                log.error("Failed to send message: {}", responseBody);
            } else {
                log.debug("Message sent successfully: {}", responseBody);
            }
            return responseBody;
        } catch (Exception e) {
            log.error("Error sending message to {}", receiveId, e);
            throw new RuntimeException("Failed to send message", e);
        }
    }
}
