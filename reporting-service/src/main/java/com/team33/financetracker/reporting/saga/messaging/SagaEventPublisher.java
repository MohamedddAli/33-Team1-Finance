package com.team33.financetracker.reporting.saga.messaging;

import com.team33.financetracker.reporting.saga.config.SagaRabbitMQConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * Thin publisher for the four saga-feedback events S5 emits on the
 * {@code report.events} exchange. Uses the qualified saga RabbitTemplate so
 * payloads are serialized as JSON objects (matching S3's listener
 * expectations) without altering the existing reporting publisher's
 * string-based wire format.
 */
@Component
public class SagaEventPublisher {

    private final RabbitTemplate sagaRabbitTemplate;

    public SagaEventPublisher(
            @Qualifier(SagaRabbitMQConfig.SAGA_RABBIT_TEMPLATE) RabbitTemplate sagaRabbitTemplate) {
        this.sagaRabbitTemplate = sagaRabbitTemplate;
    }

    public void publish(String routingKey, Object payload) {
        sagaRabbitTemplate.convertAndSend(
                SagaRabbitMQConfig.REPORT_EVENTS_EXCHANGE, routingKey, payload);
    }
}
