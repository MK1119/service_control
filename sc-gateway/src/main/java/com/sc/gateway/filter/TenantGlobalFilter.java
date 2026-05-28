package com.sc.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Global filter that ensures the {@code tenant_id} header is present on every
 * downstream request.
 * <p>
 * If the header was already set by {@link AuthGlobalFilter} this filter acts as
 * a safety net: when no {@code tenant_id} is found (e.g. on whitelisted paths
 * that skipped auth), it falls back to a default value from the request or
 * the header itself.
 * </p>
 */
@Slf4j
@Component
public class TenantGlobalFilter implements GlobalFilter, Ordered {

    private static final String TENANT_HEADER = "tenant_id";
    private static final String DEFAULT_TENANT = "default";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();

        // Check if tenant_id is already set by AuthGlobalFilter or the caller
        String tenantId = request.getHeaders().getFirst(TENANT_HEADER);

        if (!StringUtils.hasText(tenantId)) {
            // Fall back to query parameter if header is absent
            tenantId = request.getQueryParams().getFirst(TENANT_HEADER);
        }

        if (!StringUtils.hasText(tenantId)) {
            // Use default tenant for unauthenticated / whitelisted requests
            tenantId = DEFAULT_TENANT;
            log.debug("No tenant_id found, using default tenant for path: {}",
                    request.getURI().getPath());
        }

        // Ensure the header is propagated downstream
        final String resolvedTenantId = tenantId;
        ServerHttpRequest mutatedRequest = request.mutate()
                .header(TENANT_HEADER, resolvedTenantId)
                .build();

        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    @Override
    public int getOrder() {
        // Run after AuthGlobalFilter (-100) so tenant_id set by auth is preserved
        return -50;
    }
}
