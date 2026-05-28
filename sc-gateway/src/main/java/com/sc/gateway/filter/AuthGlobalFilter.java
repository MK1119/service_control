package com.sc.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * Global filter that validates JWT tokens on every request.
 * <p>
 * Whitelisted paths (e.g. login, register) are allowed through without a token.
 * When a valid token is present, {@code tenant_id} and {@code userId} are extracted
 * from the claims and forwarded as HTTP headers to downstream services.
 * </p>
 */
@Slf4j
@Component
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    private static final String TENANT_HEADER = "tenant_id";
    private static final String USER_ID_HEADER = "userId";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String CLAIM_TENANT_ID = "tenant_id";
    private static final String CLAIM_USER_ID = "userId";
    private static final String CLAIM_SUB = "sub";

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    /**
     * Paths that skip authentication entirely.
     */
    private static final List<String> AUTH_WHITELIST = Arrays.asList(
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/refresh",
            "/actuator/**",
            "/doc.html",
            "/webjars/**",
            "/swagger-resources/**",
            "/v3/api-docs/**"
    );

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // Skip auth for whitelisted paths
        if (isWhitelisted(path)) {
            return chain.filter(exchange);
        }

        // Extract token from Authorization header
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(authHeader) || !authHeader.startsWith(BEARER_PREFIX)) {
            log.warn("Missing or invalid Authorization header for path: {}", path);
            return unauthorizedResponse(exchange, "Missing or invalid Authorization header");
        }

        String token = authHeader.substring(BEARER_PREFIX.length());

        try {
            Claims claims = parseToken(token);

            String tenantId = claims.get(CLAIM_TENANT_ID, String.class);
            String userId = claims.get(CLAIM_USER_ID, String.class);
            String subject = claims.getSubject();

            if (!StringUtils.hasText(tenantId) && StringUtils.hasText(subject)) {
                tenantId = subject;
            }

            // Mutate request to add tenant and user headers for downstream services
            ServerHttpRequest mutatedRequest = request.mutate()
                    .header(TENANT_HEADER, StringUtils.hasText(tenantId) ? tenantId : "")
                    .header(USER_ID_HEADER, StringUtils.hasText(userId) ? userId : "")
                    .build();

            log.debug("Authenticated request for tenant={}, user={}, path={}", tenantId, userId, path);

            return chain.filter(exchange.mutate().request(mutatedRequest).build());

        } catch (ExpiredJwtException e) {
            log.warn("Token expired for path: {}", path);
            return unauthorizedResponse(exchange, "Token has expired");
        } catch (Exception e) {
            log.error("Token validation failed for path: {}", path, e);
            return unauthorizedResponse(exchange, "Invalid token");
        }
    }

    @Override
    public int getOrder() {
        // Run after ReactorFilterOrder (1) but before route-specific filters (0)
        return -100;
    }

    private Claims parseToken(String token) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private boolean isWhitelisted(String path) {
        return AUTH_WHITELIST.stream()
                .anyMatch(pattern -> pathMatcher.match(pattern, path));
    }

    private Mono<Void> unauthorizedResponse(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String body = String.format(
                "{\"code\":401,\"msg\":\"%s\",\"data\":null}",
                message
        );
        DataBuffer buffer = response.bufferFactory()
                .wrap(body.getBytes(StandardCharsets.UTF_8));

        return response.writeWith(Mono.just(buffer));
    }
}
