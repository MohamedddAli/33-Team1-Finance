package com.team33.financetracker.transaction.config;

import com.mongodb.MongoCredential;
import com.mongodb.MongoClientSettings;
import com.mongodb.ServerAddress;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.AbstractMongoClientConfiguration;

import java.util.List;

/**
 * SB4 silently drops the connection-related properties from
 * {@code spring.data.mongodb.*} — they moved to {@code spring.mongodb.*} but
 * the discrete env vars we set in docker-compose target the legacy prefix and
 * are ignored, so the auto-configured MongoClient falls back to
 * {@code localhost:27017}. Mirror account-service's pattern and build the
 * client from {@code @Value}-injected env vars directly.
 */
@Configuration
public class MongoConfig extends AbstractMongoClientConfiguration {

    @Value("${spring.data.mongodb.host:mongo}")
    private String host;

    @Value("${spring.data.mongodb.port:27017}")
    private int port;

    @Value("${spring.data.mongodb.username:root}")
    private String username;

    @Value("${spring.data.mongodb.password:rootpass}")
    private String password;

    @Value("${spring.data.mongodb.authentication-database:admin}")
    private String authDatabase;

    @Value("${spring.data.mongodb.database:financemongo}")
    private String database;

    @Override
    protected String getDatabaseName() {
        return database;
    }

    @Override
    public MongoClient mongoClient() {
        MongoCredential credential = MongoCredential.createCredential(
                username, authDatabase, password.toCharArray());
        return MongoClients.create(
                MongoClientSettings.builder()
                        .applyToClusterSettings(b ->
                                b.hosts(List.of(new ServerAddress(host, port))))
                        .credential(credential)
                        .build());
    }

    @Override
    protected boolean autoIndexCreation() {
        return true;
    }
}
