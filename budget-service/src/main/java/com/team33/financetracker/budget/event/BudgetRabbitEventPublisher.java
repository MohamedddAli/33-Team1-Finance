package com.team33.financetracker.budget.event;

import com.team33.financetracker.budget.config.RabbitMqConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class BudgetRabbitEventPublisher {

    private static final Logger LOGGER = LoggerFactory.getLogger(BudgetRabbitEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public BudgetRabbitEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishUsageUpdated(BudgetUsageUpdatedEvent event) {
        try {
            MDC.put("budgetId", String.valueOf(event.budgetId()));
            MDC.put("userId", String.valueOf(event.userId()));
            MDC.put("routingKey", RabbitMqConfig.BUDGET_USAGE_UPDATED_ROUTING_KEY);
            LOGGER.info("Publishing {} for budgetId={} userId={}",
                    RabbitMqConfig.BUDGET_USAGE_UPDATED_ROUTING_KEY, event.budgetId(), event.userId());
            rabbitTemplate.convertAndSend(
                    RabbitMqConfig.BUDGET_EVENTS_EXCHANGE,
                    RabbitMqConfig.BUDGET_USAGE_UPDATED_ROUTING_KEY,
                    event,
                    message -> {
                        String correlationId = MDC.get("correlationId");
                        if (correlationId != null && !correlationId.isBlank()) {
                            message.getMessageProperties().setHeader("X-Correlation-ID", correlationId);
                        }
                        message.getMessageProperties().setHeader("routingKey", RabbitMqConfig.BUDGET_USAGE_UPDATED_ROUTING_KEY);
                        return message;
                    }
            );
            LOGGER.info("Published {} for budgetId={} userId={}",
                    RabbitMqConfig.BUDGET_USAGE_UPDATED_ROUTING_KEY, event.budgetId(), event.userId());
        } finally {
            MDC.remove("budgetId");
            MDC.remove("userId");
            MDC.remove("routingKey");
        }
    }
}
