package com.team33.financetracker.reporting.saga.messaging;

import com.team33.financetracker.reporting.saga.config.SagaRabbitMQConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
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

    private static final Logger log = LoggerFactory.getLogger(SagaEventPublisher.class);

    private final RabbitTemplate sagaRabbitTemplate;

    public SagaEventPublisher(
            @Qualifier(SagaRabbitMQConfig.SAGA_RABBIT_TEMPLATE) RabbitTemplate sagaRabbitTemplate) {
        this.sagaRabbitTemplate = sagaRabbitTemplate;
    }

    public void publish(String routingKey, Object payload) {
        try {
            MDC.put("routingKey", routingKey);
            log.info("Publishing {} saga event", routingKey);
            sagaRabbitTemplate.convertAndSend(
                    SagaRabbitMQConfig.REPORT_EVENTS_EXCHANGE, routingKey, payload, message -> {
                        String correlationId = MDC.get("correlationId");
                        if (correlationId != null && !correlationId.isBlank()) {
                            message.getMessageProperties().setHeader("X-Correlation-ID", correlationId);
                        }
                        message.getMessageProperties().setHeader("routingKey", routingKey);
                        return message;
                    });
            log.info("Published {} saga event", routingKey);
        } finally {
            MDC.remove("routingKey");
        }
    }
}
