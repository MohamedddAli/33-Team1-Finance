package com.team33.financetracker.account.messaging;

import com.team33.financetracker.account.config.RabbitMQConfig;
import com.team33.financetracker.account.messaging.dto.AccountRatedEvent;
import com.team33.financetracker.account.messaging.dto.AccountStatusChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class AccountEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(AccountEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public AccountEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishStatusChanged(Long accountId, Long userId, String oldStatus, String newStatus) {
        AccountStatusChangedEvent event = new AccountStatusChangedEvent(
                accountId, userId, oldStatus, newStatus);
        publish(RabbitMQConfig.STATUS_CHANGED_KEY, event, accountId, null);
    }

    public void publishAccountRated(Long accountId, Long statementId, Double rating) {
        AccountRatedEvent event = new AccountRatedEvent(accountId, statementId, rating);
        publish(RabbitMQConfig.ACCOUNT_RATED_KEY, event, accountId, null);
    }

    private void publish(String routingKey, Object event, Long accountId, Long transactionId) {
        try {
            if (accountId != null) {
                MDC.put("accountId", String.valueOf(accountId));
            }
            if (transactionId != null) {
                MDC.put("transactionId", String.valueOf(transactionId));
            }
            MDC.put("routingKey", routingKey);
            log.info("Publishing {} event", routingKey);
            rabbitTemplate.convertAndSend(RabbitMQConfig.ACCOUNT_EVENTS_EXCHANGE, routingKey, event, message -> {
                String correlationId = MDC.get("correlationId");
                if (correlationId != null && !correlationId.isBlank()) {
                    message.getMessageProperties().setHeader("X-Correlation-ID", correlationId);
                }
                message.getMessageProperties().setHeader("routingKey", routingKey);
                return message;
            });
            log.info("Published {} event", routingKey);
        } finally {
            MDC.remove("accountId");
            MDC.remove("transactionId");
            MDC.remove("routingKey");
        }
    }
}
