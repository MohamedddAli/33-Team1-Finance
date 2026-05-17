package com.team33.financetracker.user.messaging.model;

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
 * Dedup record for Rule §16.12 — RabbitMQ at-least-once delivery means the
 * same saga event may arrive more than once. Keyed on (routingKey, business
 * id of the saga = transactionId), so the underlying broker message id is
 * irrelevant; redelivery after a container restart still collapses to the
 * existing row.
 */
@Entity
@Table(
        name = "user_processed_events",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_user_processed_event_route_event",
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
