package com.team33.financetracker.user.config;

public final class JwtConfigurationManager {

    private static final String DEFAULT_SECRET = "REPLACE_WITH_A_VALID_44_CHAR_BASE64_SECRET";
    private static final long DEFAULT_EXPIRATION_MS = 86400000L;
    private static final String DEFAULT_ALGORITHM = "HS256";

    private final String secret;
    private final long expirationMs;
    private final String algorithm;

    private static volatile JwtConfigurationManager instance;

    private JwtConfigurationManager() {
        this.secret = readString("JWT_SECRET", DEFAULT_SECRET);
        this.expirationMs = readLong("JWT_EXPIRATION_MS", DEFAULT_EXPIRATION_MS);
        this.algorithm = readString("JWT_ALGORITHM", DEFAULT_ALGORITHM);
    }

    public static JwtConfigurationManager getInstance() {
        if (instance == null) {
            synchronized (JwtConfigurationManager.class) {
                if (instance == null) {
                    instance = new JwtConfigurationManager();
                }
            }
        }
        return instance;
    }

    public String getSecret() {
        return secret;
    }

    public long getExpirationMs() {
        return expirationMs;
    }

    public String getAlgorithm() {
        return algorithm;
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
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
