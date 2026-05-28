package com.sc.channel.service;

import com.sc.channel.dto.FeishuEvent;

/**
 * Event processing service for Feishu webhook events.
 * Dispatches events to appropriate handlers based on event type.
 */
public interface EventProcessor {

    /**
     * Process a Feishu event asynchronously.
     *
     * @param event the parsed Feishu event
     */
    void processEvent(FeishuEvent event);

    /**
     * Handle incoming message events (im.message.receive_v1).
     *
     * @param event the Feishu event containing message data
     */
    void handleMessageEvent(FeishuEvent event);

    /**
     * Handle bot added to chat events (im.chat.member.bot.added_v1).
     *
     * @param event the Feishu event
     */
    void handleBotAddedEvent(FeishuEvent event);

    /**
     * Handle card action callback events.
     *
     * @param event the Feishu card action event
     */
    void handleCardActionEvent(FeishuEvent event);
}
