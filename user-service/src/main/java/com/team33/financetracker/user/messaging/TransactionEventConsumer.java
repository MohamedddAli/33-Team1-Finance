package com.team33.financetracker.user.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team33.financetracker.user.config.RabbitMQConfig;
import com.team33.financetracker.user.messaging.events.TransactionCompletedEvent;
import com.team33.financetracker.user.messaging.events.TransactionVoidedEvent;
import com.team33.financetracker.user.messaging.model.ProcessedEvent;
import com.team33.financetracker.user.messaging.repository.ProcessedEventRepository;
import com.team33.financetracker.user.repository.UserRepository;
import java.io.IOException;
import java.util.Locale;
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
public class TransactionEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(TransactionEventConsumer.class);
    private static final Set<String> VOID_ROLLBACK_STATUSES =
            Set.of("COMPLETING", "REPORT_PENDING", "REPORT_FAILED", "REPORTED");

    private final ObjectMapper objectMapper;
    private final UserRepository userRepository;
    private final ProcessedEventRepository processedEventRepository;

    public TransactionEventConsumer(ObjectMapper objectMapper,
                                    UserRepository userRepository,
                                    ProcessedEventRepository processedEventRepository) {
        this.objectMapper = objectMapper;
        this.userRepository = userRepository;
        this.processedEventRepository = processedEventRepository;
    }

    @RabbitListener(queues = RabbitMQConfig.TRANSACTION_USER_QUEUE, ackMode = "AUTO")
    @Transactional
    public void handleTransactionEvent(Message message) throws IOException {
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();
        try {
            putMessageMdc(message, routingKey);
            log.info("Consuming {} for user transaction stats", routingKey);
            if ("transaction.completed".equals(routingKey)) {
                handleCompleted(read(message, TransactionCompletedEvent.class));
            } else if ("transaction.voided".equals(routingKey)) {
                handleVoided(read(message, TransactionVoidedEvent.class));
            } else {
                log.debug("Ignoring unsupported routing key {}", routingKey);
            }
            log.info("Processed {} for user transaction stats", routingKey);
        } catch (IOException e) {
            log.error("Failed to process {} payload - dropping message", routingKey, e);
        } finally {
            MDC.clear();
        }
    }

    private void handleCompleted(TransactionCompletedEvent event) {
        if (event == null || event.userId() == null || event.transactionId() == null) {
            log.warn("Dropping transaction.completed - missing userId or transactionId");
            return;
        }
        putEventMdc(event.userId(), event.transactionId());
        if (!recordProcessed("transaction.completed", event.transactionId())) {
            log.debug("transaction.completed for txn {} already processed", event.transactionId());
            return;
        }
        int rows = userRepository.incrementTransactionsCompleted(event.userId());
        if (rows == 0) {
            log.debug("User {} not found - completed counter not incremented", event.userId());
        }
    }

    private void handleVoided(TransactionVoidedEvent event) {
        if (event == null || event.userId() == null || event.transactionId() == null) {
            log.warn("Dropping transaction.voided - missing userId or transactionId");
            return;
        }
        putEventMdc(event.userId(), event.transactionId());
        if (!recordProcessed("transaction.voided", event.transactionId())) {
            log.debug("transaction.voided for txn {} already processed", event.transactionId());
            return;
        }
        String previousStatus = event.previousStatus() == null
                ? ""
                : event.previousStatus().trim().toUpperCase(Locale.ROOT);
        int rows = VOID_ROLLBACK_STATUSES.contains(previousStatus)
                ? userRepository.compensateVoidedTransaction(event.userId())
                : userRepository.incrementTransactionsVoided(event.userId());
        if (rows == 0) {
            log.debug("User {} not found - voided counter not updated", event.userId());
        }
    }

    private <T> T read(Message message, Class<T> type) throws IOException {
        return objectMapper.readValue(message.getBody(), type);
    }

    private boolean recordProcessed(String routingKey, Long transactionId) {
        String eventId = String.valueOf(transactionId);
        if (processedEventRepository.existsByRoutingKeyAndEventId(routingKey, eventId)) {
            return false;
        }
        try {
            processedEventRepository.saveAndFlush(new ProcessedEvent(routingKey, eventId));
            return true;
        } catch (DataIntegrityViolationException e) {
            return false;
        }
    }

    private void putMessageMdc(Message message, String routingKey) {
        Object correlationId = message.getMessageProperties().getHeaders().get("X-Correlation-ID");
        if (correlationId == null) {
            correlationId = message.getMessageProperties().getCorrelationId();
        }
        if (correlationId != null) {
            MDC.put("correlationId", String.valueOf(correlationId));
        }
        MDC.put("routingKey", routingKey);
    }

    private void putEventMdc(Long userId, Long transactionId) {
        MDC.put("userId", String.valueOf(userId));
        MDC.put("transactionId", String.valueOf(transactionId));
    }
}
