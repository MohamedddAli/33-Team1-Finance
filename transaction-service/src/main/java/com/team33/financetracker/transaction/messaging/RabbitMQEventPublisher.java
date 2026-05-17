package com.team33.financetracker.transaction.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class RabbitMQEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RabbitMQEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public RabbitMQEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(String exchange, String routingKey, Object payload) {
        try {
            MDC.put("routingKey", routingKey);
            log.info("Publishing {} event", routingKey);
            rabbitTemplate.convertAndSend(exchange, routingKey, payload, message -> {
                String correlationId = MDC.get("correlationId");
                if (correlationId != null && !correlationId.isBlank()) {
                    message.getMessageProperties().setHeader("X-Correlation-ID", correlationId);
                }
                message.getMessageProperties().setHeader("routingKey", routingKey);
                return message;
            });
            log.info("Published {} event", routingKey);
        } finally {
            MDC.remove("routingKey");
        }
    }
}
