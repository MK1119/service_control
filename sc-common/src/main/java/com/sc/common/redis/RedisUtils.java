package com.sc.common.redis;

import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RTimeSeries;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Redis utility class built on top of RedissonClient.
 * <p>
 * Provides convenience methods for the most common Redis operations:
 * set, get, delete, and set-with-expiry.
 */
@Slf4j
@Component
public class RedisUtils {

    private final RedissonClient redissonClient;

    public RedisUtils(RedissonClient redissonClient) {
        this.redissonClient = redissonClient;
    }

    /**
     * Stores a value under the given key with no expiration.
     *
     * @param key   the Redis key
     * @param value the value to store
     */
    public void set(String key, Object value) {
        RBucket<Object> bucket = redissonClient.getBucket(key);
        bucket.set(value);
        log.debug("Redis SET key={}", key);
    }

    /**
     * Stores a value under the given key with an expiration.
     *
     * @param key     the Redis key
     * @param value   the value to store
     * @param timeout the expiration duration
     */
    public void set(String key, Object value, Duration timeout) {
        RBucket<Object> bucket = redissonClient.getBucket(key);
        bucket.set(value, timeout);
        log.debug("Redis SET key={}, ttl={}s", key, timeout.toSeconds());
    }

    /**
     * Retrieves the value associated with the given key.
     *
     * @param key the Redis key
     * @return the stored value, or {@code null} if the key does not exist
     */
    @SuppressWarnings("unchecked")
    public <T> T get(String key) {
        RBucket<Object> bucket = redissonClient.getBucket(key);
        return (T) bucket.get();
    }

    /**
     * Deletes the given key from Redis.
     *
     * @param key the Redis key
     * @return {@code true} if the key existed and was removed
     */
    public boolean delete(String key) {
        boolean result = redissonClient.getBucket(key).delete();
        log.debug("Redis DEL key={}, result={}", key, result);
        return result;
    }

    /**
     * Sets an expiration (TTL) on an existing key.
     *
     * @param key     the Redis key
     * @param timeout the expiration duration
     * @return {@code true} if the timeout was set successfully
     */
    public boolean expire(String key, Duration timeout) {
        boolean result = redissonClient.getBucket(key).expire(timeout);
        log.debug("Redis EXPIRE key={}, ttl={}s, result={}", key, timeout.toSeconds(), result);
        return result;
    }

    /**
     * Checks whether the given key exists in Redis.
     *
     * @param key the Redis key
     * @return {@code true} if the key exists
     */
    public boolean hasKey(String key) {
        return redissonClient.getBucket(key).isExists();
    }
}
