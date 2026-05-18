package com.team33.financetracker.account.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConversionException;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String TRANSACTION_EVENTS_EXCHANGE = "transaction.events";

    public static final String SAGA_LISTENER_QUEUE = "account.transaction.saga-listener";
    public static final String SAGA_LISTENER_DLQ = "account.transaction.saga-listener.dlq";

    public static final String TRANSACTION_APPROVED_KEY = "transaction.approved";
    public static final String TRANSACTION_COMPLETED_KEY = "transaction.completed";
    public static final String TRANSACTION_VOIDED_KEY = "transaction.voided";

    public static final String DLX_EXCHANGE = "account.transaction.saga-listener.dlx";

    @Bean
    public TopicExchange transactionEventsExchange() {
        return new TopicExchange(TRANSACTION_EVENTS_EXCHANGE);
    }

    @Bean
    public TopicExchange deadLetterExchange() {
        return new TopicExchange(DLX_EXCHANGE);
    }

    @Bean
    public Queue sagaListenerQueue() {
        return QueueBuilder.durable(SAGA_LISTENER_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", SAGA_LISTENER_DLQ)
                .build();
    }

    @Bean
    public Queue sagaListenerDLQ() {
        return QueueBuilder.durable(SAGA_LISTENER_DLQ).build();
    }

    @Bean
    public Binding bindApproved() {
        return BindingBuilder.bind(sagaListenerQueue())
                .to(transactionEventsExchange())
                .with(TRANSACTION_APPROVED_KEY);
    }

    @Bean
    public Binding bindCompleted() {
        return BindingBuilder.bind(sagaListenerQueue())
                .to(transactionEventsExchange())
                .with(TRANSACTION_COMPLETED_KEY);
    }

    @Bean
    public Binding bindVoided() {
        return BindingBuilder.bind(sagaListenerQueue())
                .to(transactionEventsExchange())
                .with(TRANSACTION_VOIDED_KEY);
    }

    @Bean
    public Binding bindDLQ() {
        return BindingBuilder.bind(sagaListenerDLQ())
                .to(deadLetterExchange())
                .with(SAGA_LISTENER_DLQ);
    }

    public static final String ACCOUNT_EVENTS_EXCHANGE = "account.events";
    public static final String STATUS_CHANGED_KEY = "account.status-changed";
    public static final String ACCOUNT_RATED_KEY = "account.rated";
    public static final String STATS_UPDATED_KEY = "account.stats-updated";

    @Bean
    public TopicExchange accountEventsExchange() {
        return new TopicExchange(ACCOUNT_EVENTS_EXCHANGE);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        // See budget-service RabbitMqConfig for full rationale — listener
        // accepts raw Message, INFERRED precedence is silently ignored when
        // the param isn't a POJO, so we physically strip __TypeId__ on
        // receive to make conversion succeed.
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
