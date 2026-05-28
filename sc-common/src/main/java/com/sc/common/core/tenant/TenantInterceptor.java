package com.sc.common.core.tenant;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Interceptor that extracts the tenant ID from the incoming request header
 * and stores it in {@link TenantContext} for the duration of the request.
 * <p>
 * The expected header name is {@code Tenant-Id}.
 */
@Slf4j
public class TenantInterceptor implements HandlerInterceptor {

    /** Header name used to transport the tenant ID */
    public static final String TENANT_HEADER = "Tenant-Id";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String tenantId = request.getHeader(TENANT_HEADER);
        if (tenantId != null && !tenantId.isBlank()) {
            TenantContext.set(tenantId);
            log.debug("Tenant context set: {}", tenantId);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        TenantContext.clear();
    }
}
