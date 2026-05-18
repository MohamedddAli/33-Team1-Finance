package com.team33.financetracker.budget.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team33.financetracker.budget.config.RabbitMqConfig;
import com.team33.financetracker.budget.model.Budget;
import com.team33.financetracker.budget.model.ProcessedEvent;
import com.team33.financetracker.budget.repository.BudgetRepository;
import com.team33.financetracker.budget.repository.ProcessedEventRepository;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class TransactionBudgetEventConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(TransactionBudgetEventConsumer.class);
    private static final Set<String> VOID_ROLLBACK_STATUSES = Set.of(
            "COMPLETING", "REPORT_PENDING", "REPORT_FAILED", "REPORTED");
    private static final Set<String> VOID_NOOP_STATUSES = Set.of("PENDING", "APPROVED");

    private final ObjectMapper objectMapper;
    private final BudgetRepository budgetRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final BudgetRabbitEventPublisher budgetRabbitEventPublisher;

    public TransactionBudgetEventConsumer(
            ObjectMapper objectMapper,
            BudgetRepository budgetRepository,
            ProcessedEventRepository processedEventRepository,
            BudgetRabbitEventPublisher budgetRabbitEventPublisher
    ) {
        this.objectMapper = objectMapper;
        this.budgetRepository = budgetRepository;
        this.processedEventRepository = processedEventRepository;
        this.budgetRabbitEventPublisher = budgetRabbitEventPublisher;
    }

    @RabbitListener(queues = RabbitMqConfig.TRANSACTION_SAGA_QUEUE)
    @Transactional
    public void consume(Message message) throws IOException {
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();
        try {
            putMdc(message, routingKey);
            LOGGER.info("Transaction event consumed start");
            if (RabbitMqConfig.TRANSACTION_COMPLETED_ROUTING_KEY.equals(routingKey)) {
                handleTransactionCompleted(read(message, TransactionCompletedEvent.class), routingKey);
            } else if (RabbitMqConfig.TRANSACTION_VOIDED_ROUTING_KEY.equals(routingKey)) {
                handleTransactionVoided(read(message, TransactionVoidedEvent.class), routingKey);
            } else {
                LOGGER.info("Ignoring unsupported transaction routing key");
            }
        } catch (RuntimeException | IOException exception) {
            LOGGER.error("Consumer error before throwing", exception);
            throw exception;
        } finally {
            MDC.clear();
        }
    }

    private void handleTransactionCompleted(TransactionCompletedEvent event, String routingKey) {
        putEventMdc(event.transactionId(), event.userId(), null);
        if (isDuplicate(routingKey, event.transactionId())) {
            LOGGER.info("Duplicate transaction.completed event detected");
            return;
        }

        Optional<Budget> matchingBudget = budgetRepository.findMatchingActiveBudgetForTransaction(
                event.userId(),
                normalizeCategory(event.category())
        );
        if (matchingBudget.isEmpty()) {
            LOGGER.info("No active matching budget for transaction.completed");
            return;
        }

        Budget budget = matchingBudget.get();
        putEventMdc(event.transactionId(), event.userId(), budget.getId());
        int changed = budgetRepository.applyTransactionCompleted(budget.getId(), safeAmount(event.amount()));
        if (changed == 0) {
            LOGGER.info("No budget row updated for transaction.completed");
            return;
        }

        Budget updatedBudget = budgetRepository.findById(budget.getId()).orElse(budget);
        LOGGER.info("Budget updated from transaction.completed");
        publishUsageUpdated(updatedBudget);
    }

    private void handleTransactionVoided(TransactionVoidedEvent event, String routingKey) {
        putEventMdc(event.transactionId(), event.userId(), null);
        String previousStatus = event.previousStatus() == null ? "" : event.previousStatus().trim().toUpperCase(Locale.ROOT);
        if (VOID_NOOP_STATUSES.contains(previousStatus)) {
            LOGGER.info("transaction.voided no-op because budget was not incremented");
            return;
        }
        if (!VOID_ROLLBACK_STATUSES.contains(previousStatus)) {
            LOGGER.info("transaction.voided ignored for previousStatus={}", previousStatus);
            return;
        }
        if (isDuplicate(routingKey, event.transactionId())) {
            LOGGER.info("Duplicate transaction.voided event detected");
            return;
        }

        Optional<Budget> matchingBudget = budgetRepository.findLatestBudgetForRollback(
                event.userId(),
                normalizeCategory(event.category())
        );
        if (matchingBudget.isEmpty()) {
            LOGGER.info("No matching budget for transaction.voided rollback");
            return;
        }

        Budget budget = matchingBudget.get();
        putEventMdc(event.transactionId(), event.userId(), budget.getId());
        int changed = budgetRepository.applyTransactionVoided(budget.getId(), safeAmount(event.amount()));
        if (changed == 0) {
            LOGGER.info("No budget row updated for transaction.voided");
            return;
        }

        Budget updatedBudget = budgetRepository.findById(budget.getId()).orElse(budget);
        LOGGER.info("Budget rollback applied for transaction.voided");
        publishUsageUpdated(updatedBudget);
    }

    private boolean isDuplicate(String routingKey, Long transactionId) {
        String eventId = String.valueOf(transactionId);
        if (processedEventRepository.existsByRoutingKeyAndEventId(routingKey, eventId)) {
            return true;
        }
        try {
            processedEventRepository.saveAndFlush(new ProcessedEvent(routingKey, eventId));
            return false;
        } catch (DataIntegrityViolationException exception) {
            return true;
        }
    }

    private void publishUsageUpdated(Budget budget) {
        budgetRabbitEventPublisher.publishUsageUpdated(new BudgetUsageUpdatedEvent(
                budget.getId(),
                budget.getUserId(),
                budget.getCategory() == null ? null : budget.getCategory().name(),
                budget.getSpentAmount(),
                budget.getStatus() == null ? null : budget.getStatus().name()
        ));
        LOGGER.info("Event published");
    }

    private <T> T read(Message message, Class<T> type) throws IOException {
        return objectMapper.readValue(message.getBody(), type);
    }

    private void putMdc(Message message, String routingKey) {
        Object correlationId = firstHeader(message, "X-Correlation-ID", "correlationId");
        if (correlationId != null) {
            MDC.put("correlationId", String.valueOf(correlationId));
        }
        MDC.put("routingKey", routingKey);
    }

    private Object firstHeader(Message message, String... names) {
        Map<String, Object> headers = message.getMessageProperties().getHeaders();
        for (String name : names) {
            Object value = headers.get(name);
            if (value != null) {
                return value;
            }
        }
        return message.getMessageProperties().getCorrelationId();
    }

    private void putEventMdc(Long transactionId, Long userId, Long budgetId) {
        if (transactionId != null) {
            MDC.put("transactionId", String.valueOf(transactionId));
        }
        if (userId != null) {
            MDC.put("userId", String.valueOf(userId));
        }
        if (budgetId != null) {
            MDC.put("budgetId", String.valueOf(budgetId));
        }
    }

    private String normalizeCategory(String category) {
        return category == null ? null : category.trim().toUpperCase(Locale.ROOT);
    }

    private Double safeAmount(Double amount) {
        return amount == null ? 0.0 : amount;
    }
}
