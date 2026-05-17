package com.team33.financetracker.user.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class RabbitMQConfig {

    public static final String USER_EVENTS_EXCHANGE = "user.events";
    public static final String TRANSACTION_EVENTS_EXCHANGE = "transaction.events";
    public static final String TRANSACTION_USER_QUEUE = "transaction.user.queue";
    public static final String TRANSACTION_USER_DLQ = "transaction.user.dlq";
    public static final String TRANSACTION_USER_DLX = "transaction.user.dlx";

    @Bean
    public TopicExchange userEventsExchange() {
        return new org.springframework.amqp.core.TopicExchange(USER_EVENTS_EXCHANGE);
    }

    @Bean
    public TopicExchange transactionEventsExchange() {
        return new TopicExchange(TRANSACTION_EVENTS_EXCHANGE);
    }

    @Bean
    public DirectExchange transactionUserDLX() {
        return new DirectExchange(TRANSACTION_USER_DLX);
    }

    @Bean
    public Queue transactionUserQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", TRANSACTION_USER_DLX);
        args.put("x-dead-letter-routing-key", TRANSACTION_USER_DLQ);
        return QueueBuilder.durable(TRANSACTION_USER_QUEUE)
                .withArguments(args)
                .build();
    }

    @Bean
    public Queue transactionUserDLQ() {
        return QueueBuilder.durable(TRANSACTION_USER_DLQ).build();
    }

    @Bean
    public Binding transactionUserDLQBinding() {
        return BindingBuilder.bind(transactionUserDLQ())
                .to(transactionUserDLX())
                .with(TRANSACTION_USER_DLQ);
    }

    @Bean
    public Binding transactionCompletedBinding(Queue transactionUserQueue, TopicExchange transactionEventsExchange) {
        return BindingBuilder.bind(transactionUserQueue)
                .to(transactionEventsExchange)
                .with("transaction.completed");
    }

    @Bean
    public Binding transactionVoidedBinding(Queue transactionUserQueue, TopicExchange transactionEventsExchange) {
        return BindingBuilder.bind(transactionUserQueue)
                .to(transactionEventsExchange)
                .with("transaction.voided");
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}