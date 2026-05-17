package com.team33.financetracker.reporting.saga.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Dedup record used by the saga consumers to implement Rule §16.12 (idempotency
 * against RabbitMQ at-least-once redelivery). Keyed on (routing key, business
 * id of the saga = transactionId) so a redelivered event is recognised even if
 * the broker reissues a different message id.
 */
@Entity
@Table(
        name = "reporting_processed_events",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_reporting_processed_event_route_event",
                columnNames = {"routing_key", "event_id"})
)
public class ProcessedEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "routing_key", nullable = false)
    private String routingKey;

    @Column(name = "event_id", nullable = false)
    private String eventId;

    @CreationTimestamp
    @Column(name = "processed_at", nullable = false, updatable = false)
    private LocalDateTime processedAt;

    public ProcessedEvent() {}

    public ProcessedEvent(String routingKey, String eventId) {
        this.routingKey = routingKey;
        this.eventId = eventId;
    }

    public Long getId() { return id; }
    public String getRoutingKey() { return routingKey; }
    public String getEventId() { return eventId; }
    public LocalDateTime getProcessedAt() { return processedAt; }
}
