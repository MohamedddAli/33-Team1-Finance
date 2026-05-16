package com.team33.financetracker.user.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String USER_EVENTS_EXCHANGE = "user.events";

    @Bean
    public org.springframework.amqp.core.TopicExchange userEventsExchange() {
        return new org.springframework.amqp.core.TopicExchange(USER_EVENTS_EXCHANGE);
    }
}