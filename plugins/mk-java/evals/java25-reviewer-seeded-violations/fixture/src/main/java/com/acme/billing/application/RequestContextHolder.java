package com.acme.billing.application;

import org.jspecify.annotations.Nullable;

/** Carries the id of the user whose request is being handled down the call stack. */
public final class RequestContextHolder {

    private static final ThreadLocal<String> CURRENT_USER = new ThreadLocal<>();

    private RequestContextHolder() {
    }

    public static void bind(String userId) {
        CURRENT_USER.set(userId);
    }

    public static @Nullable String currentUser() {
        return CURRENT_USER.get();
    }

    public static void clear() {
        CURRENT_USER.remove();
    }
}
