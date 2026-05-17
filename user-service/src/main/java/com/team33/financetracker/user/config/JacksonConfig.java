package com.team33.financetracker.user.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Explicitly provides an {@link ObjectMapper} bean. Spring Boot's
 * {@code JacksonAutoConfiguration} fails to register one on this service's
 * Spring Boot 4 + spring-cloud 2025.1.1 combination — at startup the
 * {@code TransactionEventConsumer} constructor fails to autowire its
 * {@code ObjectMapper} parameter, so the saga consumer never registers and
 * the application context refuses to start.
 *
 * <p>{@link ConditionalOnMissingBean} keeps this harmless if the
 * autoconfig ever starts working again on a future Spring Boot release.
 * {@link JavaTimeModule} mirrors what the default Jackson autoconfig
 * would have done so {@code LocalDateTime} fields on the saga payloads
 * deserialize correctly.
 */
@Configuration
public class JacksonConfig {

    @Bean
    @ConditionalOnMissingBean
    public ObjectMapper objectMapper() {
        return new ObjectMapper().registerModule(new JavaTimeModule());
    }
}
