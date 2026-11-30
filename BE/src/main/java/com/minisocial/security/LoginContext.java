package com.minisocial.security;

public final class LoginContext {

    private static final ThreadLocal<String> EMAIL = new ThreadLocal<>();

    private LoginContext() {
    }

    public static void begin(String email) {
        EMAIL.set(email);
    }

    public static String email() {
        return EMAIL.get();
    }

    public static void clear() {
        EMAIL.remove();
    }
}
