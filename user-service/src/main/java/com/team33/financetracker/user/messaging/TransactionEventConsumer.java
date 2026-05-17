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
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * S1 saga consumer (spec §8.2 — "Update user txn stats (local DB)"). Reads the
 * message body manually instead of relying on Jackson auto-conversion so the
 * routing key can drive payload deserialization and so unknown payload shapes
 * never poison the default listener factory used elsewhere in the service.
 *
 * <p>Both events flow through the existing {@code transaction.user.queue},
 * which is bound to {@code transaction.completed} and {@code transaction.voided}
 * already.
 */
@Component
public class TransactionEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(TransactionEventConsumer.class);

    /**
     * For a void cascade to be a true compensation, the transaction must have
     * been counted as "completed" first. PENDING/APPROVED voids never reached
     * that point, so they're recorded as a void without rolling back the
     * completed counter. Mirrors S4 + S5's handling of {@code previousStatus}.
     */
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
            if ("transaction.completed".equals(routingKey)) {
                handleCompleted(read(message, TransactionCompletedEvent.class));
            } else if ("transaction.voided".equals(routingKey)) {
                handleVoided(read(message, TransactionVoidedEvent.class));
            } else {
                log.debug("Ignoring unsupported routing key {}", routingKey);
            }
        } catch (IOException e) {
            // Bad payload — log and ACK so it doesn't poison-pill the queue.
            // A retry won't help; an unparseable body will fail every time.
            log.error("Failed to parse {} payload — dropping message", routingKey, e);
        }
    }

    private void handleCompleted(TransactionCompletedEvent event) {
        if (event == null || event.userId() == null || event.transactionId() == null) {
            log.warn("Dropping transaction.completed — missing userId or transactionId");
            return;
        }
        if (!recordProcessed("transaction.completed", event.transactionId())) {
            log.debug("transaction.completed for txn {} already processed",
                    event.transactionId());
            return;
        }
        int rows = userRepository.incrementTransactionsCompleted(event.userId());
        if (rows == 0) {
            log.debug("User {} not found — completed counter not incremented",
                    event.userId());
        }
    }

    private void handleVoided(TransactionVoidedEvent event) {
        if (event == null || event.userId() == null || event.transactionId() == null) {
            log.warn("Dropping transaction.voided — missing userId or transactionId");
            return;
        }
        if (!recordProcessed("transaction.voided", event.transactionId())) {
            log.debug("transaction.voided for txn {} already processed",
                    event.transactionId());
            return;
        }
        String previousStatus = event.previousStatus() == null
                ? ""
                : event.previousStatus().trim().toUpperCase(Locale.ROOT);
        int rows = VOID_ROLLBACK_STATUSES.contains(previousStatus)
                ? userRepository.compensateVoidedTransaction(event.userId())
                : userRepository.incrementTransactionsVoided(event.userId());
        if (rows == 0) {
            log.debug("User {} not found — voided counter not updated", event.userId());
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
}
