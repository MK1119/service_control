package com.sc.channel.service.impl;

import com.sc.channel.service.DeduplicationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Deduplication service implementation using Redis.
 * Uses SETNX for atomic duplicate detection with TTL-based expiration.
 */
@Slf4j
@Service
public class DeduplicationServiceImpl implements DeduplicationService {

    private static final String MESSAGE_DEDUP_PREFIX = "channel:dedup:message:";
    private static final String EVENT_DEDUP_PREFIX = "channel:dedup:event:";

    private final StringRedisTemplate stringRedisTemplate;

    public DeduplicationServiceImpl(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public boolean isDuplicate(String messageId, int expireSeconds) {
        String key = MESSAGE_DEDUP_PREFIX + messageId;
        Boolean result = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", expireSeconds, TimeUnit.SECONDS);
        boolean isDuplicate = Boolean.FALSE.equals(result);
        if (isDuplicate) {
            log.debug("Duplicate message detected: {}", messageId);
        }
        return isDuplicate;
    }

    @Override
    public void markProcessed(String messageId, int expireSeconds) {
        String key = MESSAGE_DEDUP_PREFIX + messageId;
        stringRedisTemplate.opsForValue().set(key, "1", expireSeconds, TimeUnit.SECONDS);
        log.debug("Marked message as processed: {}", messageId);
    }

    @Override
    public boolean isEventHashDuplicate(String eventHash, int expireSeconds) {
        String key = EVENT_DEDUP_PREFIX + eventHash;
        Boolean result = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", expireSeconds, TimeUnit.SECONDS);
        boolean isDuplicate = Boolean.FALSE.equals(result);
        if (isDuplicate) {
            log.debug("Duplicate event hash detected: {}", eventHash);
        }
        return isDuplicate;
    }
}
