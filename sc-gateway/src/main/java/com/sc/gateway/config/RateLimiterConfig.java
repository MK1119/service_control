package com.sc.gateway.config;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import reactor.core.publisher.Mono;

/**
 * Rate limiter configuration backed by Redis.
 * <p>
 * Uses Spring Cloud Gateway's {@link RedisRateLimiter} (token-bucket algorithm)
 * with a Redis-backed {@link org.springframework.data.redis.core.ReactiveStringRedisTemplate}.
 * </p>
 * <p>
 * Three key resolvers are provided:
 * <ul>
 *   <li>{@link #ipKeyResolver} - default, limits per client IP</li>
 *   <li>{@link #tenantKeyResolver} - limits per tenant</li>
 *   <li>{@link #userKeyResolver} - limits per authenticated user</li>
 * </ul>
 * </p>
 */
@Configuration
public class RateLimiterConfig {

    /**
     * Default Redis rate limiter.
     * <p>
     * Tokens per second: 100, replenish rate: 100, burst capacity: 200.
     * These values can be overridden via Spring Boot properties or
     * per-route configuration.
     * </p>
     */
    @Bean
    public RedisRateLimiter redisRateLimiter() {
        // default-replenish-rate, default-burst-capacity, default-requested-tokens
        return new RedisRateLimiter(100, 200, 1);
    }

    /**
     * Rate limit key resolver using the client IP address.
     * This is the primary (default) strategy.
     */
    @Bean
    @Primary
    public KeyResolver ipKeyResolver() {
        return exchange -> Mono.just(
                exchange.getRequest().getRemoteAddress() != null
                        ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                        : "anonymous"
        );
    }

    /**
     * Rate limit key resolver using the tenant identifier from the request header.
     */
    @Bean
    public KeyResolver tenantKeyResolver() {
        return exchange -> {
            String tenantId = exchange.getRequest().getHeaders().getFirst("tenant_id");
            return Mono.just(tenantId != null ? tenantId : "default");
        };
    }

    /**
     * Rate limit key resolver using the authenticated user ID from the request header.
     */
    @Bean
    public KeyResolver userKeyResolver() {
        return exchange -> {
            String userId = exchange.getRequest().getHeaders().getFirst("userId");
            return Mono.just(userId != null ? userId : "anonymous");
        };
    }
}
