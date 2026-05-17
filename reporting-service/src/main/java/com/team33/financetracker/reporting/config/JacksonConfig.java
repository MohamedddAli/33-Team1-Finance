package com.team33.financetracker.reporting.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Explicitly provides an {@link ObjectMapper} bean. Spring Boot's
 * {@code JacksonAutoConfiguration} fails to register one on this service's
 * Spring Boot 4 + spring-cloud combination — startup fails because
 * {@code ReportingJwtHelper}, the existing saga publisher, and the saga
 * audit listeners all autowire {@code ObjectMapper}.
 *
 * <p>{@link ConditionalOnMissingBean} keeps this from clashing if the
 * autoconfig ever activates on a future Spring Boot release.
 * {@code findAndRegisterModules()} discovers any datatype modules on the
 * classpath (JSR-310, Jdk8, etc.) without forcing a hard dependency this
 * service hasn't otherwise opted into.
 */
@Configuration
public class JacksonConfig {

    @Bean
    @ConditionalOnMissingBean
    public ObjectMapper objectMapper() {
        return new ObjectMapper().findAndRegisterModules();
    }
}
