package com.team33.financetracker.reporting.saga.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Saga-only Rabbit wiring (spec §8.7, §8.9, §8.10). Kept in its own class with
 * qualified beans so the pre-existing {@code reporting.events.exchange} setup
 * (managed by {@link com.team33.financetracker.reporting.messaging.ReportingRabbitMQConfig})
 * is not disturbed — that publisher serializes payloads to strings manually
 * and would break if forced through the saga's Jackson converter.
 */
@Configuration
public class SagaRabbitMQConfig {

    /** Exchange S3 publishes the choreography trigger and compensation events on (spec §5). */
    public static final String TRANSACTION_EVENTS_EXCHANGE = "transaction.events";

    /** Exchange S5 publishes saga-feedback events on (spec §8.7). S3 binds 4 queues to this. */
    public static final String REPORT_EVENTS_EXCHANGE = "report.events";

    /** Exchange S2 publishes account-domain events on (spec §5). Bound here for audit enrichment. */
    public static final String ACCOUNT_EVENTS_EXCHANGE = "account.events";

    public static final String DLQ_EXCHANGE = "reporting.saga.dlq-exchange";

    public static final String TRANSACTION_COMPLETED_ROUTING_KEY = "transaction.completed";
    public static final String TRANSACTION_VOIDED_ROUTING_KEY = "transaction.voided";
    public static final String REPORT_INITIATED_ROUTING_KEY = "report.initiated";
    public static final String REPORT_COMPLETED_ROUTING_KEY = "report.completed";
    public static final String REPORT_FAILED_ROUTING_KEY = "report.failed";
    public static final String REPORT_REVERTED_ROUTING_KEY = "report.reverted";
    public static final String ACCOUNT_STATUS_CHANGED_ROUTING_KEY = "account.status-changed";
    public static final String ACCOUNT_RATED_ROUTING_KEY = "account.rated";
    public static final String ACCOUNT_STATS_UPDATED_ROUTING_KEY = "account.stats-updated";

    public static final String TRANSACTION_COMPLETED_QUEUE =
            "reporting.saga.transaction-completed";
    public static final String TRANSACTION_VOIDED_QUEUE =
            "reporting.saga.transaction-voided";
    public static final String ACCOUNT_AUDIT_QUEUE =
            "reporting.audit.account-events";

    public static final String SAGA_RABBIT_TEMPLATE = "sagaRabbitTemplate";
    public static final String SAGA_LISTENER_CONTAINER_FACTORY =
            "sagaRabbitListenerContainerFactory";

    @Bean
    public TopicExchange transactionEventsExchange() {
        return new TopicExchange(TRANSACTION_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange reportEventsExchange() {
        return new TopicExchange(REPORT_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange sagaDlqExchange() {
        return new TopicExchange(DLQ_EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange accountEventsExchange() {
        return new TopicExchange(ACCOUNT_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public Queue transactionCompletedQueue() {
        return sagaQueue(TRANSACTION_COMPLETED_QUEUE);
    }

    @Bean
    public Queue transactionVoidedQueue() {
        return sagaQueue(TRANSACTION_VOIDED_QUEUE);
    }

    @Bean
    public Queue accountAuditQueue() {
        return sagaQueue(ACCOUNT_AUDIT_QUEUE);
    }

    @Bean
    public Queue transactionCompletedDlq() {
        return QueueBuilder.durable(TRANSACTION_COMPLETED_QUEUE + ".dlq").build();
    }

    @Bean
    public Queue transactionVoidedDlq() {
        return QueueBuilder.durable(TRANSACTION_VOIDED_QUEUE + ".dlq").build();
    }

    @Bean
    public Queue accountAuditDlq() {
        return QueueBuilder.durable(ACCOUNT_AUDIT_QUEUE + ".dlq").build();
    }

    @Bean
    public Binding transactionCompletedBinding() {
        return BindingBuilder.bind(transactionCompletedQueue())
                .to(transactionEventsExchange())
                .with(TRANSACTION_COMPLETED_ROUTING_KEY);
    }

    @Bean
    public Binding transactionVoidedBinding() {
        return BindingBuilder.bind(transactionVoidedQueue())
                .to(transactionEventsExchange())
                .with(TRANSACTION_VOIDED_ROUTING_KEY);
    }

    @Bean
    public Binding transactionCompletedDlqBinding() {
        return BindingBuilder.bind(transactionCompletedDlq())
                .to(sagaDlqExchange())
                .with(TRANSACTION_COMPLETED_QUEUE + ".dead");
    }

    @Bean
    public Binding transactionVoidedDlqBinding() {
        return BindingBuilder.bind(transactionVoidedDlq())
                .to(sagaDlqExchange())
                .with(TRANSACTION_VOIDED_QUEUE + ".dead");
    }

    @Bean
    public Binding accountStatusChangedBinding() {
        return BindingBuilder.bind(accountAuditQueue())
                .to(accountEventsExchange())
                .with(ACCOUNT_STATUS_CHANGED_ROUTING_KEY);
    }

    @Bean
    public Binding accountRatedBinding() {
        return BindingBuilder.bind(accountAuditQueue())
                .to(accountEventsExchange())
                .with(ACCOUNT_RATED_ROUTING_KEY);
    }

    @Bean
    public Binding accountStatsUpdatedBinding() {
        return BindingBuilder.bind(accountAuditQueue())
                .to(accountEventsExchange())
                .with(ACCOUNT_STATS_UPDATED_ROUTING_KEY);
    }

    @Bean
    public Binding accountAuditDlqBinding() {
        return BindingBuilder.bind(accountAuditDlq())
                .to(sagaDlqExchange())
                .with(ACCOUNT_AUDIT_QUEUE + ".dead");
    }

    @Bean
    public Jackson2JsonMessageConverter sagaMessageConverter(ObjectMapper objectMapper) {
        // Pass the application's ObjectMapper through so JavaTimeModule (and
        // any other modules JacksonConfig registered via findAndRegisterModules)
        // are visible to AMQP payload deserialization. Without this, the
        // converter builds its own bare ObjectMapper and TransactionCompleted
        // Event's LocalDateTime completedAt field fails to deserialize.
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean(name = SAGA_RABBIT_TEMPLATE)
    public RabbitTemplate sagaRabbitTemplate(ConnectionFactory connectionFactory,
                                             Jackson2JsonMessageConverter sagaMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(sagaMessageConverter);
        return template;
    }

    @Bean(name = SAGA_LISTENER_CONTAINER_FACTORY)
    public SimpleRabbitListenerContainerFactory sagaRabbitListenerContainerFactory(
            ConnectionFactory connectionFactory,
            Jackson2JsonMessageConverter sagaMessageConverter) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(sagaMessageConverter);
        factory.setDefaultRequeueRejected(false);
        return factory;
    }

    private static Queue sagaQueue(String queueName) {
        return QueueBuilder.durable(queueName)
                .withArgument("x-dead-letter-exchange", DLQ_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", queueName + ".dead")
                .build();
    }
}
