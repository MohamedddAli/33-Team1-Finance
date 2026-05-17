package com.team33.financetracker.user.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.team33.financetracker.user.messaging.model.ProcessedEvent;
import com.team33.financetracker.user.messaging.repository.ProcessedEventRepository;
import com.team33.financetracker.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Covers spec §8.2 (user stats update) + §8.6 Scenario D (idempotency) and the
 * void-with-previousStatus dispatch logic. The consumer takes raw Message
 * bodies and dispatches by routing key, so tests assemble messages directly
 * rather than going through Spring's listener container.
 */
@ExtendWith(MockitoExtension.class)
class TransactionEventConsumerTest {

    @Mock private UserRepository userRepository;
    @Mock private ProcessedEventRepository processedEventRepository;

    private ObjectMapper objectMapper;
    private TransactionEventConsumer consumer;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        consumer = new TransactionEventConsumer(
                objectMapper, userRepository, processedEventRepository);
    }

    @Test
    void completedEvent_incrementsUserCounter() throws Exception {
        Message message = jsonMessage("transaction.completed",
                "{\"transactionId\":1,\"userId\":10,\"accountId\":100,\"category\":\"FOOD\"," +
                "\"type\":\"EXPENSE\",\"amount\":500.0,\"completedAt\":\"2026-05-17T10:00:00\"}");
        when(userRepository.incrementTransactionsCompleted(10L)).thenReturn(1);

        consumer.handleTransactionEvent(message);

        verify(userRepository).incrementTransactionsCompleted(10L);
        verify(processedEventRepository).saveAndFlush(any(ProcessedEvent.class));
        verify(userRepository, never()).compensateVoidedTransaction(any());
    }

    @Test
    void completedEvent_duplicateDeliveryIsNoOp() throws Exception {
        Message message = jsonMessage("transaction.completed",
                "{\"transactionId\":1,\"userId\":10,\"amount\":500.0}");
        when(processedEventRepository.existsByRoutingKeyAndEventId(
                "transaction.completed", "1")).thenReturn(true);

        consumer.handleTransactionEvent(message);

        verify(userRepository, never()).incrementTransactionsCompleted(any());
        verify(processedEventRepository, never()).saveAndFlush(any());
    }

    @Test
    void voidedEvent_previousStatusRolledBackCompensates() throws Exception {
        Message message = jsonMessage("transaction.voided",
                "{\"transactionId\":2,\"userId\":10,\"amount\":500.0," +
                "\"previousStatus\":\"COMPLETING\",\"reason\":\"report_failed\"}");
        when(userRepository.compensateVoidedTransaction(10L)).thenReturn(1);

        consumer.handleTransactionEvent(message);

        verify(userRepository).compensateVoidedTransaction(10L);
        verify(userRepository, never()).incrementTransactionsVoided(any());
        verify(processedEventRepository).saveAndFlush(any(ProcessedEvent.class));
    }

    @Test
    void voidedEvent_previousStatusPendingJustIncrementsVoided() throws Exception {
        Message message = jsonMessage("transaction.voided",
                "{\"transactionId\":3,\"userId\":10,\"amount\":500.0," +
                "\"previousStatus\":\"PENDING\",\"reason\":\"user_request\"}");
        when(userRepository.incrementTransactionsVoided(10L)).thenReturn(1);

        consumer.handleTransactionEvent(message);

        verify(userRepository).incrementTransactionsVoided(10L);
        verify(userRepository, never()).compensateVoidedTransaction(any());
    }

    @Test
    void voidedEvent_previousStatusApprovedJustIncrementsVoided() throws Exception {
        // APPROVED never incremented the completed counter (S1 only counts on
        // transaction.completed), so void compensation is just a voided++ — not
        // a completed-- as well. Mirrors S4's distinction.
        Message message = jsonMessage("transaction.voided",
                "{\"transactionId\":4,\"userId\":10,\"amount\":500.0," +
                "\"previousStatus\":\"APPROVED\",\"reason\":\"duplicate\"}");
        when(userRepository.incrementTransactionsVoided(10L)).thenReturn(1);

        consumer.handleTransactionEvent(message);

        verify(userRepository).incrementTransactionsVoided(10L);
        verify(userRepository, never()).compensateVoidedTransaction(any());
    }

    @Test
    void unsupportedRoutingKey_ignored() throws Exception {
        Message message = jsonMessage("transaction.approved",
                "{\"transactionId\":5,\"userId\":10}");

        consumer.handleTransactionEvent(message);

        verifyNoInteractions(userRepository);
        verify(processedEventRepository, never()).saveAndFlush(any());
    }

    @Test
    void malformedPayload_dropsWithoutThrow() throws Exception {
        Message message = jsonMessage("transaction.completed", "{not-json");

        consumer.handleTransactionEvent(message);

        verifyNoInteractions(userRepository);
    }

    private static Message jsonMessage(String routingKey, String json) {
        MessageProperties props = new MessageProperties();
        props.setReceivedRoutingKey(routingKey);
        props.setContentType("application/json");
        return new Message(json.getBytes(StandardCharsets.UTF_8), props);
    }
}
