package com.sc.common.core.tenant;

/**
 * ThreadLocal holder for the current tenant ID.
 * <p>
 * Use {@link #set(String)} to store the tenant ID at the beginning of a request,
 * and {@link #get()} to retrieve it downstream. Always call {@link #clear()}
 * when the request completes (e.g. in a filter or interceptor afterCompletion)
 * to prevent thread-local leaks in pooled threads.
 */
public final class TenantContext {

    private static final ThreadLocal<String> TENANT_ID = new ThreadLocal<>();

    private TenantContext() {
    }

    /**
     * Sets the tenant ID for the current thread.
     *
     * @param tenantId the tenant identifier
     */
    public static void set(String tenantId) {
        TENANT_ID.set(tenantId);
    }

    /**
     * Returns the tenant ID for the current thread, or {@code null} if not set.
     *
     * @return the tenant identifier
     */
    public static String get() {
        return TENANT_ID.get();
    }

    /**
     * Removes the tenant ID from the current thread.
     * <p>
     * This method <strong>must</strong> be called when the request completes
     * to avoid thread-local leaks.
     */
    public static void clear() {
        TENANT_ID.remove();
    }
}
