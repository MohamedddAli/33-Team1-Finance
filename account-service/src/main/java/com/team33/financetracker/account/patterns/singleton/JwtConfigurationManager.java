package com.team33.financetracker.account.patterns.singleton;

public class JwtConfigurationManager {

    private static volatile JwtConfigurationManager instance;

    private final String secret;
    private final long expiration;

    // Private constructor (IMPORTANT)
    private JwtConfigurationManager() {
        this.secret = "my-secret-key-123456789";
        this.expiration = 3600000; // 1 hour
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
}