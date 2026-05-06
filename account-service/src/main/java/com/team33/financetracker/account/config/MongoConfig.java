package com.team33.financetracker.account.config;

import com.mongodb.MongoCredential;
import com.mongodb.ServerAddress;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.MongoClientSettings;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.AbstractMongoClientConfiguration;

import java.util.List;

@Configuration
public class MongoConfig extends AbstractMongoClientConfiguration {

    @Value("${spring.data.mongodb.host:localhost}")
    private String host;

    @Value("${spring.data.mongodb.port:27017}")
    private int port;

    @Value("${spring.data.mongodb.username:root}")
    private String username;

    @Value("${spring.data.mongodb.password:rootpass}")
    private String password;

    @Value("${spring.data.mongodb.authentication-database:admin}")
    private String authDatabase;

    @Value("${spring.data.mongodb.database:accountdb}")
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
                        .build()
        );
    }

    @Override
    protected boolean autoIndexCreation() {
        return true;
    }
}
