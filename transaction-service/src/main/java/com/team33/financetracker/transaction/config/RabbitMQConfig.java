package com.team33.financetracker.transaction.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String TRANSACTION_EVENTS_EXCHANGE = "transaction.events";
    public static final String USER_EVENTS_EXCHANGE = "user.events";
    public static final String ACCOUNT_EVENTS_EXCHANGE = "account.events";
    public static final String REPORT_EVENTS_EXCHANGE = "report.events";

    public static final String TRANSACTION_DLX = "transaction.dlx";

    @Bean
    public TopicExchange transactionEventsExchange() {
        return new TopicExchange(TRANSACTION_EVENTS_EXCHANGE);
    }
    
    @Bean
    public TopicExchange userEventsExchange() {
        return new TopicExchange(USER_EVENTS_EXCHANGE);
    }
    
    @Bean
    public TopicExchange accountEventsExchange() {
        return new TopicExchange(ACCOUNT_EVENTS_EXCHANGE);
    }
    
    @Bean
    public TopicExchange reportEventsExchange() {
        return new TopicExchange(REPORT_EVENTS_EXCHANGE);
    }

    @Bean
    public DirectExchange transactionDlx() {
        return new DirectExchange(TRANSACTION_DLX);
    }

    // DLQs
    @Bean
    public Queue userListenerDlq() {
        return new Queue("transaction.user-listener.dlq");
    }

    @Bean
    public Queue accountListenerDlq() {
        return new Queue("transaction.account-listener.dlq");
    }

    @Bean
    public Queue sagaFeedbackDlq() {
        return new Queue("transaction.saga-feedback.dlq");
    }

    // Main Queues
    @Bean
    public Queue userListenerQueue() {
        return QueueBuilder.durable("transaction.user-listener")
                .withArgument("x-dead-letter-exchange", TRANSACTION_DLX)
                .withArgument("x-dead-letter-routing-key", "dlq.user-listener")
                .build();
    }

    @Bean
    public Queue accountListenerQueue() {
        return QueueBuilder.durable("transaction.account-listener")
                .withArgument("x-dead-letter-exchange", TRANSACTION_DLX)
                .withArgument("x-dead-letter-routing-key", "dlq.account-listener")
                .build();
    }

    @Bean
    public Queue sagaFeedbackQueue() {
        return QueueBuilder.durable("transaction.saga-feedback")
                .withArgument("x-dead-letter-exchange", TRANSACTION_DLX)
                .withArgument("x-dead-letter-routing-key", "dlq.saga-feedback")
                .build();
    }

    // DLQ Bindings
    @Bean
    public Binding userListenerDlqBinding() {
        return BindingBuilder.bind(userListenerDlq()).to(transactionDlx()).with("dlq.user-listener");
    }

    @Bean
    public Binding accountListenerDlqBinding() {
        return BindingBuilder.bind(accountListenerDlq()).to(transactionDlx()).with("dlq.account-listener");
    }

    @Bean
    public Binding sagaFeedbackDlqBinding() {
        return BindingBuilder.bind(sagaFeedbackDlq()).to(transactionDlx()).with("dlq.saga-feedback");
    }

    // Main Queue Bindings
    @Bean
    public Binding userDeactivatedBinding() {
        return BindingBuilder.bind(userListenerQueue()).to(userEventsExchange()).with("user.deactivated");
    }

    @Bean
    public Binding accountStatusChangedBinding() {
        return BindingBuilder.bind(accountListenerQueue()).to(accountEventsExchange()).with("account.status-changed");
    }

    @Bean
    public Binding reportInitiatedBinding() {
        return BindingBuilder.bind(sagaFeedbackQueue()).to(reportEventsExchange()).with("report.initiated");
    }

    @Bean
    public Binding reportCompletedBinding() {
        return BindingBuilder.bind(sagaFeedbackQueue()).to(reportEventsExchange()).with("report.completed");
    }

    @Bean
    public Binding reportFailedBinding() {
        return BindingBuilder.bind(sagaFeedbackQueue()).to(reportEventsExchange()).with("report.failed");
    }

    @Bean
    public Binding reportRevertedBinding() {
        return BindingBuilder.bind(sagaFeedbackQueue()).to(reportEventsExchange()).with("report.reverted");
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }
}
