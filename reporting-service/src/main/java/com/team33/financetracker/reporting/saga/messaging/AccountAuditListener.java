package com.team33.financetracker.reporting.saga.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team33.financetracker.reporting.saga.audit.ReportAuditTrail;
import com.team33.financetracker.reporting.saga.config.SagaRabbitMQConfig;
import com.team33.financetracker.reporting.saga.events.AccountRatedEvent;
import com.team33.financetracker.reporting.saga.events.AccountStatusChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Best-effort audit-trail consumer for {@code account.*} events (spec §8.11
 * "S5 deliverables"). The {@code reporting.audit.account-events} queue
 * receives every account-domain event so the audit collection can answer
 * "what happened to this account around the time of this report?" without
 * the saga itself depending on Mongo availability.
 *
 * <p>All writes flow through {@link ReportAuditTrail#logAccountEvent} which
 * swallows Mongo failures by design — these messages are enrichment, not
 * choreography state, and a failed write must not block other consumers.
 */
@Component
public class AccountAuditListener {

    private static final Logger log = LoggerFactory.getLogger(AccountAuditListener.class);

    private final ObjectMapper objectMapper;
    private final ReportAuditTrail auditTrail;

    public AccountAuditListener(ObjectMapper objectMapper, ReportAuditTrail auditTrail) {
        this.objectMapper = objectMapper;
        this.auditTrail = auditTrail;
    }

    @RabbitListener(
            queues = SagaRabbitMQConfig.ACCOUNT_AUDIT_QUEUE,
            containerFactory = SagaRabbitMQConfig.SAGA_LISTENER_CONTAINER_FACTORY)
    public void handleAccountEvent(Message message) {
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();
        try {
            switch (routingKey) {
                case SagaRabbitMQConfig.ACCOUNT_STATUS_CHANGED_ROUTING_KEY ->
                        handleStatusChanged(read(message, AccountStatusChangedEvent.class));
                case SagaRabbitMQConfig.ACCOUNT_RATED_ROUTING_KEY ->
                        handleRated(read(message, AccountRatedEvent.class));
                case SagaRabbitMQConfig.ACCOUNT_STATS_UPDATED_ROUTING_KEY ->
                        handleStatsUpdated(message);
                default -> log.debug("Ignoring unsupported account routing key {}", routingKey);
            }
        } catch (IOException e) {
            // Bad payload — log and ACK to avoid poison-pill loop. These are
            // enrichment events; losing one to a parse error is acceptable.
            log.warn("Failed to parse {} payload — dropping audit entry", routingKey, e);
        }
    }

    private void handleStatusChanged(AccountStatusChangedEvent event) {
        if (event == null || event.accountId() == null) return;
        String message = String.format("Account %d status %s -> %s",
                event.accountId(), event.oldStatus(), event.newStatus());
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("oldStatus", event.oldStatus());
        metadata.put("newStatus", event.newStatus());
        auditTrail.logAccountEvent(
                "ACCOUNT_STATUS_CHANGED",
                event.accountId(),
                event.userId(),
                message,
                metadata);
    }

    private void handleRated(AccountRatedEvent event) {
        if (event == null || event.accountId() == null) return;
        String message = String.format("Account %d rated %s on statement %s",
                event.accountId(), event.rating(), event.statementId());
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("statementId", event.statementId());
        metadata.put("rating", event.rating());
        auditTrail.logAccountEvent(
                "ACCOUNT_RATED",
                event.accountId(),
                null,
                message,
                metadata);
    }

    /**
     * S2 does not (yet) publish a typed payload for {@code account.stats-updated}
     * but the spec reserves the routing key, so the binding is in place and
     * arrivals are recorded as opaque metadata. When S2 ships a real payload
     * we can deserialize it specifically; until then we capture the raw body.
     */
    @SuppressWarnings("unchecked")
    private void handleStatsUpdated(Message message) throws IOException {
        Map<String, Object> payload = objectMapper.readValue(message.getBody(), Map.class);
        Object accountIdRaw = payload.get("accountId");
        Long accountId = (accountIdRaw instanceof Number n) ? n.longValue() : null;
        Object userIdRaw = payload.get("userId");
        Long userId = (userIdRaw instanceof Number n) ? n.longValue() : null;
        auditTrail.logAccountEvent(
                "ACCOUNT_STATS_UPDATED",
                accountId,
                userId,
                "Account stats updated",
                payload);
    }

    private <T> T read(Message message, Class<T> type) throws IOException {
        return objectMapper.readValue(message.getBody(), type);
    }
}
