package com.team33.financetracker.budget.security;

public final class JwtConfigurationManager {

    private static final String DEFAULT_SECRET = "REPLACE_WITH_A_VALID_44_CHAR_BASE64_SECRET";
    private static final long DEFAULT_EXPIRATION_MS = 86_400_000L;

    private final String secret;
    private final long expirationMs;

    private JwtConfigurationManager() {
        this.secret = readString("JWT_SECRET", DEFAULT_SECRET);
        this.expirationMs = readLong("JWT_EXPIRATION_MS", DEFAULT_EXPIRATION_MS);
    }

    public static JwtConfigurationManager getInstance() {
        return Holder.INSTANCE;
    }

    public String getSecret() {
        return secret;
    }

    public long getExpirationMs() {
        return expirationMs;
    }

    private static String readString(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static long readLong(String name, long fallback) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            return fallback;
        }

        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static final class Holder {
        private static final JwtConfigurationManager INSTANCE = new JwtConfigurationManager();
    }
}
