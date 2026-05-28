package com.sc.channel.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sc.channel.dto.FeishuEvent;
import com.sc.channel.entity.MessageRecord;
import com.sc.channel.mapper.MessageRecordMapper;
import com.sc.channel.service.EventProcessor;
import com.sc.channel.service.FeishuService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Event processing implementation.
 * Dispatches Feishu events and routes messages to the agent service for AI response.
 */
@Slf4j
@Service
public class EventProcessorImpl implements EventProcessor {

    private final FeishuService feishuService;
    private final MessageRecordMapper messageRecordMapper;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    @Value("${agent-service.base-url:http://localhost:8083}")
    private String agentServiceBaseUrl;

    @Value("${agent-service.chat-endpoint:/api/agent/chat}")
    private String chatEndpoint;

    public EventProcessorImpl(FeishuService feishuService,
                              MessageRecordMapper messageRecordMapper,
                              ObjectMapper objectMapper) {
        this.feishuService = feishuService;
        this.messageRecordMapper = messageRecordMapper;
        this.objectMapper = objectMapper;
        this.restTemplate = new RestTemplate();
    }

    @Override
    @Async
    public void processEvent(FeishuEvent event) {
        if (event == null || event.getHeader() == null) {
            log.warn("Received null or invalid event, skipping");
            return;
        }

        String eventType = event.getHeader().getEventType();
        log.info("Processing event type: {}", eventType);

        try {
            switch (eventType) {
                case "im.message.receive_v1" -> handleMessageEvent(event);
                case "im.chat.member.bot.added_v1" -> handleBotAddedEvent(event);
                case "card.action.trigger" -> handleCardActionEvent(event);
                default -> log.info("Unhandled event type: {}", eventType);
            }
        } catch (Exception e) {
            log.error("Error processing event type: {}", eventType, e);
        }
    }

    @Override
    @Async
    public void handleMessageEvent(FeishuEvent event) {
        try {
            Map<String, Object> eventData = event.getEvent();
            if (eventData == null || !eventData.containsKey("message")) {
                log.warn("Message event missing message data");
                return;
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> message = (Map<String, Object>) eventData.get("message");
            String messageId = (String) message.get("message_id");
            String chatId = (String) message.get("chat_id");
            String chatType = (String) message.get("chat_type");
            String msgType = (String) message.get("message_type");
            String content = (String) message.get("content");

            // Extract sender info
            @SuppressWarnings("unchecked")
            Map<String, Object> sender = (Map<String, Object>) eventData.get("sender");
            String senderId = "";
            if (sender != null && sender.containsKey("sender_id")) {
                @SuppressWarnings("unchecked")
                Map<String, Object> senderIdMap = (Map<String, Object>) sender.get("sender_id");
                senderId = (String) senderIdMap.get("open_id");
            }

            log.info("Received message from {} in chat {} (type: {}): {}", senderId, chatId, msgType, content);

            // Save inbound message record
            saveMessageRecord(messageId, chatId, senderId, content, msgType, "IN");

            // Skip bot's own messages
            if (sender != null && "app".equals(sender.get("sender_type"))) {
                log.debug("Skipping bot's own message");
                return;
            }

            // Extract text content for AI processing
            String textContent = extractTextContent(content, msgType);
            if (textContent == null || textContent.isBlank()) {
                log.debug("No text content to process, skipping");
                return;
            }

            // Route to agent service for AI response
            String aiResponse = routeToAgentService(textContent, senderId, chatId);

            // Send AI response back to Feishu
            if (aiResponse != null && !aiResponse.isBlank()) {
                String replyContent = objectMapper.writeValueAsString(Map.of("text", aiResponse));
                String replyMessageId = objectMapper.readTree(
                        feishuService.replyMessage(messageId, "text", replyContent))
                        .path("data").path("message_id").asText(null);

                saveMessageRecord(replyMessageId, chatId, "bot", aiResponse, "text", "OUT");
                log.info("AI response sent to chat {}", chatId);
            }
        } catch (Exception e) {
            log.error("Error handling message event", e);
        }
    }

    @Override
    @Async
    public void handleBotAddedEvent(FeishuEvent event) {
        try {
            Map<String, Object> eventData = event.getEvent();
            log.info("Bot was added to chat: {}", eventData);

            // Send a welcome message when bot is added to a new chat
            if (eventData != null && eventData.containsKey("chat_id")) {
                String chatId = (String) eventData.get("chat_id");
                String welcomeMessage = "Hello! I am an AI assistant. Feel free to ask me anything!";
                feishuService.sendTextMessage("chat_id", chatId, welcomeMessage);
                log.info("Sent welcome message to chat {}", chatId);
            }
        } catch (Exception e) {
            log.error("Error handling bot added event", e);
        }
    }

    @Override
    @Async
    public void handleCardActionEvent(FeishuEvent event) {
        try {
            Map<String, Object> eventData = event.getEvent();
            log.info("Processing card action event: {}", eventData);

            // Extract action info from card callback
            if (eventData != null && eventData.containsKey("action")) {
                @SuppressWarnings("unchecked")
                Map<String, Object> action = (Map<String, Object>) eventData.get("action");
                String actionValue = action != null ? String.valueOf(action.get("value")) : null;
                log.info("Card action value: {}", actionValue);

                // Handle specific card actions (e.g., button clicks)
                // This can be extended based on card design
            }
        } catch (Exception e) {
            log.error("Error handling card action event", e);
        }
    }

    /**
     * Route user message to the agent service for AI response.
     */
    private String routeToAgentService(String text, String userId, String chatId) {
        try {
            String url = agentServiceBaseUrl + chatEndpoint;

            Map<String, Object> request = Map.of(
                    "message", text,
                    "userId", userId,
                    "conversationId", chatId,
                    "channelType", "FEISHU"
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> httpEntity = new HttpEntity<>(request, headers);

            String response = restTemplate.postForObject(url, httpEntity, String.class);
            if (response != null) {
                JsonNode responseJson = objectMapper.readTree(response);
                if (responseJson.has("data")) {
                    return responseJson.path("data").path("reply").asText();
                }
            }
            log.warn("No reply from agent service for message in chat {}", chatId);
            return "I am processing your request. Please wait a moment.";
        } catch (Exception e) {
            log.error("Error routing message to agent service", e);
            return "Sorry, I encountered an issue processing your request. Please try again later.";
        }
    }

    /**
     * Extract text content from message based on type.
     */
    private String extractTextContent(String content, String msgType) {
        try {
            JsonNode contentNode = objectMapper.readTree(content);
            if ("text".equals(msgType)) {
                return contentNode.path("text").asText();
            } else if ("post".equals(msgType)) {
                // Extract text from rich text (post) message
                // Posts have a "content" array with nested text elements
                return contentNode.toString();
            }
            return contentNode.toString();
        } catch (Exception e) {
            log.warn("Failed to parse message content: {}", content, e);
            return content;
        }
    }

    /**
     * Save a message record to the database.
     */
    private void saveMessageRecord(String messageId, String chatId, String senderId,
                                   String content, String messageType, String direction) {
        try {
            MessageRecord record = new MessageRecord();
            record.setMessageId(messageId);
            record.setSenderId(senderId);
            record.setContent(content);
            record.setMessageType(messageType != null ? messageType.toUpperCase() : "TEXT");
            record.setDirection(direction);
            record.setStatus(direction.equals("OUT") ? 1 : 0);
            record.setCreateTime(LocalDateTime.now());
            record.setUpdateTime(LocalDateTime.now());
            messageRecordMapper.insert(record);
        } catch (Exception e) {
            log.error("Failed to save message record: messageId={}", messageId, e);
        }
    }
}
