package com.vuln.session;

/**
 * 当前请求的会话（租户）标识。由 SessionFilter 在每个请求开始时设置、结束时清除。
 * 单机多用户隔离以该 sid 为命名空间。
 */
public final class SessionContext {

    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private SessionContext() {
    }

    public static void set(String sid) {
        CURRENT.set(sid);
    }

    public static String get() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }
}
