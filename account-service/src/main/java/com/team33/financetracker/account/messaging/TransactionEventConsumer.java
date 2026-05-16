package com.team33.financetracker.account.messaging;

import com.team33.financetracker.account.config.RabbitMQConfig;
import com.team33.financetracker.account.messaging.dto.TransactionEventDTO;
import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.repository.AccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Component
public class TransactionEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(TransactionEventConsumer.class);

    private final AccountRepository accountRepository;

    public TransactionEventConsumer(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @RabbitListener(queues = RabbitMQConfig.SAGA_LISTENER_QUEUE)
    @Transactional
    public void handleTransactionEvent(TransactionEventDTO event) {
        log.info("Received transaction event: status={}, accountId={}, type={}, amount={}",
                event.getStatus(), event.getAccountId(), event.getType(), event.getAmount());

        switch (event.getStatus()) {
            case "APPROVED" -> handleApproved(event);
            case "COMPLETED" -> handleCompleted(event);
            case "VOIDED" -> handleVoided(event);
            default -> log.warn("Unknown transaction event status: {}", event.getStatus());
        }
    }

    private void handleApproved(TransactionEventDTO event) {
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
        Account account = accountRepository.findById(event.getAccountId())
                .orElseThrow(() -> new RuntimeException(
                        "Account not found: " + event.getAccountId()));

        log.info("COMPLETED: transaction={} for account={}",
                event.getTransactionId(), event.getAccountId());
    }

    private void handleVoided(TransactionEventDTO event) {
        Set<String> balanceAppliedStatuses = Set.of(
                "APPROVED", "COMPLETING", "REPORT_PENDING", "REPORT_FAILED");

        Account account = accountRepository.findById(event.getAccountId())
                .orElseThrow(() -> new RuntimeException(
                        "Account not found: " + event.getAccountId()));

        if (balanceAppliedStatuses.contains(event.getPreviousStatus())) {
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