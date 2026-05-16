package com.team33.financetracker.account.messaging;

import com.team33.financetracker.account.config.RabbitMQConfig;
import com.team33.financetracker.account.messaging.dto.AccountRatedEvent;
import com.team33.financetracker.account.messaging.dto.AccountStatusChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.ACCOUNT_EVENTS_EXCHANGE,
                RabbitMQConfig.STATUS_CHANGED_KEY,
                event);
        log.info("Published account.status-changed: accountId={}, {} -> {}",
                accountId, oldStatus, newStatus);
    }

    public void publishAccountRated(Long accountId, Long statementId, Double rating) {
        AccountRatedEvent event = new AccountRatedEvent(accountId, statementId, rating);
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.ACCOUNT_EVENTS_EXCHANGE,
                RabbitMQConfig.ACCOUNT_RATED_KEY,
                event);
        log.info("Published account.rated: accountId={}, statementId={}, rating={}",
                accountId, statementId, rating);
    }
}