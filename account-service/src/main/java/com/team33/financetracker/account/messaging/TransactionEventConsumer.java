package com.team33.financetracker.account.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team33.financetracker.account.config.RabbitMQConfig;
import com.team33.financetracker.account.messaging.dto.TransactionEventDTO;
import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.repository.AccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.Set;

/**
 * Consumes transaction-domain events for account-side balance maintenance.
 * Dispatches on the received routing key — the spec'd saga payloads
 * (TransactionCompletedEvent §8.3, TransactionVoidedEvent §8.4) do not
 * carry a {@code status} field, so the previous status-switch produced
 * a NullPointerException on every saga delivery.
 *
 * <p>Bad payloads are logged and ACKed to avoid poison-pill retries.
 */
@Component
public class TransactionEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(TransactionEventConsumer.class);

    /** previousStatus values that imply the approval-time balance debit was committed. */
    private static final Set<String> BALANCE_APPLIED_STATUSES = Set.of(
            "APPROVED", "COMPLETING", "REPORT_PENDING", "REPORT_FAILED", "REPORTED");

    private final AccountRepository accountRepository;
    private final ObjectMapper objectMapper;

    public TransactionEventConsumer(AccountRepository accountRepository,
                                    ObjectMapper objectMapper) {
        this.accountRepository = accountRepository;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = RabbitMQConfig.SAGA_LISTENER_QUEUE)
    @Transactional
    public void handleTransactionEvent(Message message) {
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();
        TransactionEventDTO event;
        try {
            event = objectMapper.readValue(message.getBody(), TransactionEventDTO.class);
        } catch (IOException e) {
            // Malformed payload — ACK to drop, no point retrying.
            log.warn("Failed to parse {} payload — dropping. {}", routingKey, e.getMessage());
            return;
        }

        log.info("Received {} for accountId={} type={} amount={}",
                routingKey, event.getAccountId(), event.getType(), event.getAmount());

        switch (routingKey) {
            case RabbitMQConfig.TRANSACTION_APPROVED_KEY -> handleApproved(event);
            case RabbitMQConfig.TRANSACTION_COMPLETED_KEY -> handleCompleted(event);
            case RabbitMQConfig.TRANSACTION_VOIDED_KEY -> handleVoided(event);
            default -> log.warn("Unknown transaction event routing key: {}", routingKey);
        }
    }

    private void handleApproved(TransactionEventDTO event) {
        if (event.getAccountId() == null || event.getType() == null || event.getAmount() == null) {
            log.warn("Skipping APPROVED: missing accountId/type/amount");
            return;
        }
        Account account = accountRepository.findById(event.getAccountId())
                .orElseThrow(() -> new RuntimeException(
                        "Account not found: " + event.getAccountId()));

        switch (event.getType()) {
            case "INCOME" -> {
                account.setBalance(account.getBalance() + event.getAmount());
                accountRepository.save(account);
                log.info("APPROVED INCOME: account={} balance now={}",
                        account.getId(), account.getBalance());
            }
            case "EXPENSE" -> {
                account.setBalance(account.getBalance() - event.getAmount());
                accountRepository.save(account);
                log.info("APPROVED EXPENSE: account={} balance now={}",
                        account.getId(), account.getBalance());
            }
            case "TRANSFER" -> {
                account.setBalance(account.getBalance() - event.getAmount());
                accountRepository.save(account);
                log.info("APPROVED TRANSFER deduct: source={} balance now={}",
                        account.getId(), account.getBalance());

                if (event.getToAccountId() != null) {
                    Account destination = accountRepository.findById(event.getToAccountId())
                            .orElseThrow(() -> new RuntimeException(
                                    "Destination account not found: " + event.getToAccountId()));
                    destination.setBalance(destination.getBalance() + event.getAmount());
                    accountRepository.save(destination);
                    log.info("APPROVED TRANSFER credit: dest={} balance now={}",
                            destination.getId(), destination.getBalance());
                }
            }
            default -> log.warn("Unknown transaction type for APPROVED: {}", event.getType());
        }
    }

    private void handleCompleted(TransactionEventDTO event) {
        log.info("COMPLETED: transaction={} for account={}",
                event.getTransactionId(), event.getAccountId());
        // Balance was already adjusted on APPROVED. Nothing to do on
        // saga-forward completion.
    }

    private void handleVoided(TransactionEventDTO event) {
        if (event.getAccountId() == null || event.getType() == null || event.getAmount() == null) {
            log.warn("Skipping VOIDED: missing accountId/type/amount");
            return;
        }
        Account account = accountRepository.findById(event.getAccountId())
                .orElseThrow(() -> new RuntimeException(
                        "Account not found: " + event.getAccountId()));

        if (BALANCE_APPLIED_STATUSES.contains(event.getPreviousStatus())) {
            switch (event.getType()) {
                case "INCOME" -> {
                    account.setBalance(account.getBalance() - event.getAmount());
                    log.info("VOIDED reversal INCOME: account={} balance now={}",
                            account.getId(), account.getBalance());
                }
                case "EXPENSE" -> {
                    account.setBalance(account.getBalance() + event.getAmount());
                    log.info("VOIDED reversal EXPENSE: account={} balance now={}",
                            account.getId(), account.getBalance());
                }
                case "TRANSFER" -> {
                    account.setBalance(account.getBalance() + event.getAmount());
                    log.info("VOIDED reversal TRANSFER credit-back: source={} balance now={}",
                            account.getId(), account.getBalance());

                    if (event.getToAccountId() != null) {
                        Account destination = accountRepository.findById(event.getToAccountId())
                                .orElseThrow(() -> new RuntimeException(
                                        "Destination account not found: " + event.getToAccountId()));
                        destination.setBalance(destination.getBalance() - event.getAmount());
                        accountRepository.save(destination);
                        log.info("VOIDED reversal TRANSFER deduct-back: dest={} balance now={}",
                                destination.getId(), destination.getBalance());
                    }
                }
                default -> log.warn("Unknown type for VOIDED reversal: {}", event.getType());
            }
            accountRepository.save(account);
        } else {
            log.info("VOIDED no-op for balance: previousStatus={} was never applied",
                    event.getPreviousStatus());
        }

        log.info("VOIDED: transaction={} for account={}, previousStatus={}",
                event.getTransactionId(), event.getAccountId(), event.getPreviousStatus());
    }
}
