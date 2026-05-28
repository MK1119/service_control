package com.sc.channel.service;

/**
 * Message deduplication service using Redis.
 * Prevents duplicate processing of webhook events.
 */
public interface DeduplicationService {

    /**
     * Check if a message has already been processed.
     * Uses Redis SETNX for fast atomic dedup.
     *
     * @param messageId  the unique message/event ID from Feishu
     * @param expireSeconds  TTL for the dedup key in seconds
     * @return true if this is a duplicate (already processed), false if new
     */
    boolean isDuplicate(String messageId, int expireSeconds);

    /**
     * Mark a message as processed in Redis.
     *
     * @param messageId  the unique message/event ID
     * @param expireSeconds  TTL for the dedup key in seconds
     */
    void markProcessed(String messageId, int expireSeconds);

    /**
     * Check if a specific event hash has been seen.
     * Used for content-level deduplication.
     *
     * @param eventHash  SHA-256 hash of the event payload
     * @param expireSeconds  TTL for the dedup key
     * @return true if duplicate
     */
    boolean isEventHashDuplicate(String eventHash, int expireSeconds);
}
