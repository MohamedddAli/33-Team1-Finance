package com.team33.financetracker.transaction.messaging;

import com.team33.financetracker.transaction.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Component
public class TransactionEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(TransactionEventConsumer.class);

    private final TransactionRepository transactionRepository;

    public TransactionEventConsumer(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @RabbitListener(queues = "transaction.user-listener")
    @Transactional
    public void handleUserDeactivated(Map<String, Object> payload, Message message) {
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();
        if ("user.deactivated".equals(routingKey)) {
            Long userId = getLongFromPayload(payload, "userId", "id");
            if (userId != null) {
                int updated = transactionRepository.voidPendingTransactionsForUser(userId);
                log.info("Voided {} pending transactions for deactivated user {}", updated, userId);
            }
        }
    }

    @RabbitListener(queues = "transaction.account-listener")
    @Transactional
    public void handleAccountStatusChanged(Map<String, Object> payload, Message message) {
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();
        if ("account.status-changed".equals(routingKey)) {
            Long accountId = getLongFromPayload(payload, "accountId", "id");
            String newStatus = (String) payload.get("newStatus");
            if (newStatus == null) {
                newStatus = (String) payload.get("status"); // fallback
            }
            if (accountId != null && ("FROZEN".equals(newStatus) || "CLOSED".equals(newStatus))) {
                int updated = transactionRepository.voidPendingTransactionsForAccount(accountId);
                log.info("Voided {} pending transactions for account {} with new status {}", updated, accountId, newStatus);
            }
        }
    }

    private Long getLongFromPayload(Map<String, Object> payload, String primaryKey, String fallbackKey) {
        Object val = payload.get(primaryKey);
        if (val == null) {
            val = payload.get(fallbackKey);
        }
        if (val instanceof Number n) {
            return n.longValue();
        } else if (val instanceof String s) {
            try {
                return Long.parseLong(s);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }
}
