package com.team33.financetracker.account.patterns.singleton;

public class JwtConfigurationManager {

    private static final String DEFAULT_SECRET = "WL2GIPbAK8ifui7qP5q+reFVrYXFt2Z3O6FQbOZfzzE=";
    private static final long DEFAULT_EXPIRATION_MS = 3600000L;

    private static volatile JwtConfigurationManager instance;

    private final String secret;
    private final long expiration;

    // Private constructor (IMPORTANT)
    private JwtConfigurationManager() {
        this.secret = readString("JWT_SECRET", DEFAULT_SECRET);
        this.expiration = readLong("JWT_EXPIRATION_MS", DEFAULT_EXPIRATION_MS);
    }

    // Thread-safe Singleton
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

    public long getExpiration() {
        return expiration;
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
