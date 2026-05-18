package com.team33.financetracker.transaction.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String TRANSACTION_EVENTS_EXCHANGE = "transaction.events";
    public static final String USER_EVENTS_EXCHANGE = "user.events";
    public static final String ACCOUNT_EVENTS_EXCHANGE = "account.events";

    public static final String TRANSACTION_DLX = "transaction.dlx";

    // ── Saga-feedback (S3 consumes report.* from S5) — spec §8.7 ─────────────
    public static final String REPORT_EVENTS_EXCHANGE = "report.events";

    public static final String SAGA_FEEDBACK_DLQ_EXCHANGE =
            "transaction.saga-feedback.dlq-exchange";

    public static final String REPORT_INITIATED_ROUTING_KEY = "report.initiated";
    public static final String REPORT_COMPLETED_ROUTING_KEY = "report.completed";
    public static final String REPORT_FAILED_ROUTING_KEY = "report.failed";
    public static final String REPORT_REVERTED_ROUTING_KEY = "report.reverted";

    public static final String REPORT_INITIATED_QUEUE =
            "transaction.saga-feedback.report-initiated";
    public static final String REPORT_COMPLETED_QUEUE =
            "transaction.saga-feedback.report-completed";
    public static final String REPORT_FAILED_QUEUE =
            "transaction.saga-feedback.report-failed";
    public static final String REPORT_REVERTED_QUEUE =
            "transaction.saga-feedback.report-reverted";

    @Bean
    public TopicExchange transactionEventsExchange() {
        return new TopicExchange(TRANSACTION_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange userEventsExchange() {
        return new TopicExchange(USER_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange accountEventsExchange() {
        return new TopicExchange(ACCOUNT_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange reportEventsExchange() {
        return new TopicExchange(REPORT_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange sagaFeedbackDlqExchange() {
        return new TopicExchange(SAGA_FEEDBACK_DLQ_EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange transactionDlx() {
        return new DirectExchange(TRANSACTION_DLX, true, false);
    }

    @Bean
    public Queue reportInitiatedQueue() {
        return sagaFeedbackQueue(REPORT_INITIATED_QUEUE, REPORT_INITIATED_ROUTING_KEY);
    }

    @Bean
    public Queue reportCompletedQueue() {
        return sagaFeedbackQueue(REPORT_COMPLETED_QUEUE, REPORT_COMPLETED_ROUTING_KEY);
    }

    @Bean
    public Queue reportFailedQueue() {
        return sagaFeedbackQueue(REPORT_FAILED_QUEUE, REPORT_FAILED_ROUTING_KEY);
    }

    @Bean
    public Queue reportRevertedQueue() {
        return sagaFeedbackQueue(REPORT_REVERTED_QUEUE, REPORT_REVERTED_ROUTING_KEY);
    }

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
    public Queue reportInitiatedDlq() {
        return QueueBuilder.durable(REPORT_INITIATED_QUEUE + ".dlq").build();
    }

    @Bean
    public Queue reportCompletedDlq() {
        return QueueBuilder.durable(REPORT_COMPLETED_QUEUE + ".dlq").build();
    }

    @Bean
    public Queue reportFailedDlq() {
        return QueueBuilder.durable(REPORT_FAILED_QUEUE + ".dlq").build();
    }

    @Bean
    public Queue reportRevertedDlq() {
        return QueueBuilder.durable(REPORT_REVERTED_QUEUE + ".dlq").build();
    }

    @Bean
    public Queue userListenerDlq() {
        return QueueBuilder.durable("transaction.user-listener.dlq").build();
    }

    @Bean
    public Queue accountListenerDlq() {
        return QueueBuilder.durable("transaction.account-listener.dlq").build();
    }

    @Bean
    public Binding reportInitiatedBinding() {
        return BindingBuilder.bind(reportInitiatedQueue())
                .to(reportEventsExchange()).with(REPORT_INITIATED_ROUTING_KEY);
    }

    @Bean
    public Binding reportCompletedBinding() {
        return BindingBuilder.bind(reportCompletedQueue())
                .to(reportEventsExchange()).with(REPORT_COMPLETED_ROUTING_KEY);
    }

    @Bean
    public Binding reportFailedBinding() {
        return BindingBuilder.bind(reportFailedQueue())
                .to(reportEventsExchange()).with(REPORT_FAILED_ROUTING_KEY);
    }

    @Bean
    public Binding reportRevertedBinding() {
        return BindingBuilder.bind(reportRevertedQueue())
                .to(reportEventsExchange()).with(REPORT_REVERTED_ROUTING_KEY);
    }

    @Bean
    public Binding userDeactivatedBinding() {
        return BindingBuilder.bind(userListenerQueue())
                .to(userEventsExchange()).with("user.deactivated");
    }

    @Bean
    public Binding accountStatusChangedBinding() {
        return BindingBuilder.bind(accountListenerQueue())
                .to(accountEventsExchange()).with("account.status-changed");
    }

    @Bean
    public Binding reportInitiatedDlqBinding() {
        return BindingBuilder.bind(reportInitiatedDlq())
                .to(sagaFeedbackDlqExchange()).with(REPORT_INITIATED_QUEUE + ".dead");
    }

    @Bean
    public Binding reportCompletedDlqBinding() {
        return BindingBuilder.bind(reportCompletedDlq())
                .to(sagaFeedbackDlqExchange()).with(REPORT_COMPLETED_QUEUE + ".dead");
    }

    @Bean
    public Binding reportFailedDlqBinding() {
        return BindingBuilder.bind(reportFailedDlq())
                .to(sagaFeedbackDlqExchange()).with(REPORT_FAILED_QUEUE + ".dead");
    }

    @Bean
    public Binding reportRevertedDlqBinding() {
        return BindingBuilder.bind(reportRevertedDlq())
                .to(sagaFeedbackDlqExchange()).with(REPORT_REVERTED_QUEUE + ".dead");
    }

    @Bean
    public Binding userListenerDlqBinding() {
        return BindingBuilder.bind(userListenerDlq())
                .to(transactionDlx()).with("dlq.user-listener");
    }

    @Bean
    public Binding accountListenerDlqBinding() {
        return BindingBuilder.bind(accountListenerDlq())
                .to(transactionDlx()).with("dlq.account-listener");
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        // findAndRegisterModules picks up jackson-datatype-jsr310 so the
        // TransactionCompletedEvent.completedAt (LocalDateTime) serializes.
        com.fasterxml.jackson.databind.ObjectMapper mapper =
                new com.fasterxml.jackson.databind.ObjectMapper().findAndRegisterModules();
        return new Jackson2JsonMessageConverter(mapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory,
            Jackson2JsonMessageConverter messageConverter,
            @Value("${spring.rabbitmq.listener.simple.auto-startup:true}") boolean autoStartup) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter);
        factory.setDefaultRequeueRejected(false);
        factory.setAutoStartup(autoStartup);
        return factory;
    }

    private static Queue sagaFeedbackQueue(String queueName, String routingKey) {
        return QueueBuilder.durable(queueName)
                .withArgument("x-dead-letter-exchange", SAGA_FEEDBACK_DLQ_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", queueName + ".dead")
                .build();
    }
}
