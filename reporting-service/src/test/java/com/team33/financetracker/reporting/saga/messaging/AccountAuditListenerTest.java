package com.team33.financetracker.reporting.saga.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team33.financetracker.reporting.saga.audit.ReportAuditTrail;
import com.team33.financetracker.reporting.saga.config.SagaRabbitMQConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Covers the §8.11 deliverable "consumer for account.rated +
 * account.stats-updated (best-effort audit-trail enrichment)" plus the
 * additional account.status-changed binding declared in the saga config.
 * The listener dispatches purely off the routing key and writes through
 * {@link ReportAuditTrail}; the trail itself is mocked so we only assert
 * the dispatch shape, not the Mongo write path.
 */
@ExtendWith(MockitoExtension.class)
class AccountAuditListenerTest {

    @Mock private ReportAuditTrail auditTrail;
    private ObjectMapper objectMapper;
    private AccountAuditListener listener;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        listener = new AccountAuditListener(objectMapper, auditTrail);
    }

    @Test
    void accountStatusChanged_logsAuditEntry() {
        Message message = jsonMessage(
                SagaRabbitMQConfig.ACCOUNT_STATUS_CHANGED_ROUTING_KEY,
                "{\"accountId\":100,\"userId\":10,\"oldStatus\":\"ACTIVE\"," +
                "\"newStatus\":\"FROZEN\"}");

        listener.handleAccountEvent(message);

        ArgumentCaptor<Map<String, Object>> metadataCaptor =
                ArgumentCaptor.forClass(Map.class);
        verify(auditTrail).logAccountEvent(
                eq("ACCOUNT_STATUS_CHANGED"),
                eq(100L),
                eq(10L),
                any(),
                metadataCaptor.capture());
        assertThat(metadataCaptor.getValue())
                .containsEntry("oldStatus", "ACTIVE")
                .containsEntry("newStatus", "FROZEN");
    }

    @Test
    void accountRated_logsAuditEntry() {
        Message message = jsonMessage(
                SagaRabbitMQConfig.ACCOUNT_RATED_ROUTING_KEY,
                "{\"accountId\":100,\"statementId\":5,\"rating\":4.5}");

        listener.handleAccountEvent(message);

        ArgumentCaptor<Map<String, Object>> metadataCaptor =
                ArgumentCaptor.forClass(Map.class);
        verify(auditTrail).logAccountEvent(
                eq("ACCOUNT_RATED"),
                eq(100L),
                eq(null),
                any(),
                metadataCaptor.capture());
        assertThat(metadataCaptor.getValue())
                .containsEntry("statementId", 5L)
                .containsEntry("rating", 4.5);
    }

    @Test
    void accountStatsUpdated_logsRawPayloadMetadata() {
        Message message = jsonMessage(
                SagaRabbitMQConfig.ACCOUNT_STATS_UPDATED_ROUTING_KEY,
                "{\"accountId\":100,\"userId\":10,\"totalDeposits\":1500.0," +
                "\"totalWithdrawals\":300.0}");

        listener.handleAccountEvent(message);

        ArgumentCaptor<Map<String, Object>> metadataCaptor =
                ArgumentCaptor.forClass(Map.class);
        verify(auditTrail).logAccountEvent(
                eq("ACCOUNT_STATS_UPDATED"),
                eq(100L),
                eq(10L),
                any(),
                metadataCaptor.capture());
        assertThat(metadataCaptor.getValue())
                .containsEntry("totalDeposits", 1500.0)
                .containsEntry("totalWithdrawals", 300.0);
    }

    @Test
    void unknownRoutingKey_ignored() {
        Message message = jsonMessage("account.something-weird", "{\"x\":1}");

        listener.handleAccountEvent(message);

        verifyNoInteractions(auditTrail);
    }

    @Test
    void malformedPayload_dropsWithoutThrow() {
        Message message = jsonMessage(
                SagaRabbitMQConfig.ACCOUNT_RATED_ROUTING_KEY, "{not-json");

        listener.handleAccountEvent(message);

        verify(auditTrail, never()).logAccountEvent(any(), any(), any(), any(), any());
    }

    @Test
    void missingAccountId_skipsAuditCall() {
        Message message = jsonMessage(
                SagaRabbitMQConfig.ACCOUNT_STATUS_CHANGED_ROUTING_KEY,
                "{\"userId\":10,\"oldStatus\":\"ACTIVE\",\"newStatus\":\"FROZEN\"}");

        listener.handleAccountEvent(message);

        verifyNoInteractions(auditTrail);
    }

    private static Message jsonMessage(String routingKey, String json) {
        MessageProperties props = new MessageProperties();
        props.setReceivedRoutingKey(routingKey);
        props.setContentType("application/json");
        return new Message(json.getBytes(StandardCharsets.UTF_8), props);
    }
}
