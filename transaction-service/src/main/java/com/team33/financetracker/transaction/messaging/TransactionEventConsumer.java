package com.team33.financetracker.transaction.messaging;

import com.team33.financetracker.transaction.config.RabbitMQConfig;
import com.team33.financetracker.transaction.events.TransactionVoidedEvent;
import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionStatus;
import com.team33.financetracker.transaction.repository.TransactionRepository;
import com.team33.financetracker.transaction.service.TransactionService;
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
    private final TransactionService transactionService;
    private final RabbitMQEventPublisher eventPublisher;

    public TransactionEventConsumer(TransactionRepository transactionRepository,
                                    TransactionService transactionService,
                                    RabbitMQEventPublisher eventPublisher) {
        this.transactionRepository = transactionRepository;
        this.transactionService = transactionService;
        this.eventPublisher = eventPublisher;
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

    @RabbitListener(queues = "transaction.saga-feedback")
    @Transactional
    public void handleSagaFeedback(Map<String, Object> payload, Message message) {
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();
        Long txnId = getLongFromPayload(payload, "transactionId", "id");
        if (txnId == null) {
            log.warn("Saga feedback event {} missing transactionId", routingKey);
            return;
        }

        switch (routingKey) {
            case "report.initiated":
                transactionRepository.updateTransactionStatus(txnId, TransactionStatus.REPORT_PENDING.name());
                log.info("Marked transaction {} as REPORT_PENDING", txnId);
                break;
            case "report.completed":
                int updated = transactionRepository.markTransactionReported(txnId);
                if (updated > 0) {
                    log.info("Marked transaction {} as REPORTED", txnId);
                } else {
                    log.warn("Failed to mark transaction {} as REPORTED (might not be REPORT_PENDING)", txnId);
                }
                break;
            case "report.failed":
                transactionRepository.updateTransactionStatus(txnId, TransactionStatus.REPORT_FAILED.name());
                log.info("Marked transaction {} as REPORT_FAILED", txnId);
                
                // publish transaction.voided
                try {
                    Transaction txn = transactionService.getTransactionById(txnId);
                    eventPublisher.publish(
                            RabbitMQConfig.TRANSACTION_EVENTS_EXCHANGE,
                            "transaction.voided",
                            new TransactionVoidedEvent(
                                    txn.getId(),
                                    txn.getUserId(),
                                    txn.getAccountId(),
                                    txn.getToAccountId(),
                                    txn.getCategory() != null ? txn.getCategory().name() : null,
                                    txn.getType() != null ? txn.getType().name() : null,
                                    txn.getAmount(),
                                    TransactionStatus.REPORT_FAILED.name(),
                                    "Report snapshot creation failed"
                            )
                    );
                    log.info("Published transaction.voided for failed transaction {}", txnId);
                } catch (Exception e) {
                    log.error("Failed to retrieve transaction {} to publish voided event: {}", txnId, e.getMessage());
                }
                break;
            case "report.reverted":
                transactionRepository.updateTransactionStatus(txnId, TransactionStatus.REVERTED.name());
                log.info("Marked transaction {} as REVERTED", txnId);
                break;
            default:
                log.warn("Unknown routing key {} on saga-feedback queue", routingKey);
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
