package com.team33.financetracker.budget.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConversionException;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableRabbit
public class RabbitMqConfig {

    public static final String BUDGET_EVENTS_EXCHANGE = "budget.events";
    public static final String TRANSACTION_EVENTS_EXCHANGE = "transaction.events";
    public static final String TRANSACTION_SAGA_QUEUE = "budget.transaction.saga-listener";
    public static final String TRANSACTION_SAGA_DLQ = "budget.transaction.saga-listener.dlq";
    public static final String TRANSACTION_SAGA_DLQ_ROUTING_KEY = "budget.transaction.saga-listener.dlq";
    public static final String TRANSACTION_COMPLETED_ROUTING_KEY = "transaction.completed";
    public static final String TRANSACTION_VOIDED_ROUTING_KEY = "transaction.voided";
    public static final String BUDGET_USAGE_UPDATED_ROUTING_KEY = "budget.usage-updated";

    @Bean
    public TopicExchange budgetEventsExchange() {
        return new TopicExchange(BUDGET_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange transactionEventsExchange() {
        return new TopicExchange(TRANSACTION_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public Queue transactionSagaQueue() {
        return QueueBuilder.durable(TRANSACTION_SAGA_QUEUE)
                .deadLetterExchange(TRANSACTION_EVENTS_EXCHANGE)
                .deadLetterRoutingKey(TRANSACTION_SAGA_DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue transactionSagaDeadLetterQueue() {
        return QueueBuilder.durable(TRANSACTION_SAGA_DLQ).build();
    }

    @Bean
    public Binding transactionCompletedBinding(Queue transactionSagaQueue, TopicExchange transactionEventsExchange) {
        return BindingBuilder.bind(transactionSagaQueue)
                .to(transactionEventsExchange)
                .with(TRANSACTION_COMPLETED_ROUTING_KEY);
    }

    @Bean
    public Binding transactionVoidedBinding(Queue transactionSagaQueue, TopicExchange transactionEventsExchange) {
        return BindingBuilder.bind(transactionSagaQueue)
                .to(transactionEventsExchange)
                .with(TRANSACTION_VOIDED_ROUTING_KEY);
    }

    @Bean
    public Binding transactionSagaDeadLetterBinding(Queue transactionSagaDeadLetterQueue, TopicExchange transactionEventsExchange) {
        return BindingBuilder.bind(transactionSagaDeadLetterQueue)
                .to(transactionEventsExchange)
                .with(TRANSACTION_SAGA_DLQ_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jacksonJsonMessageConverter() {
        // Producer (transaction-service) embeds its own class name in the
        // __TypeId__ header. Our @RabbitListener accepts a raw Message and
        // re-deserializes the body against our local event class, so we don't
        // need the producer's type at all. INFERRED precedence is silently
        // ignored when the listener method param is Message — Spring AMQP
        // still tries to resolve the header and throws ClassNotFoundException.
        // Strip the header on receive so the type mapper falls back to a
        // default and conversion succeeds.
        Jackson2JsonMessageConverter c = new Jackson2JsonMessageConverter() {
            @Override
            public Object fromMessage(Message message) throws MessageConversionException {
                message.getMessageProperties().getHeaders().remove("__TypeId__");
                return super.fromMessage(message);
            }
        };
        DefaultJackson2JavaTypeMapper mapper = new DefaultJackson2JavaTypeMapper();
        mapper.setTrustedPackages("*");
        mapper.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        c.setJavaTypeMapper(mapper);
        return c;
    }
}
