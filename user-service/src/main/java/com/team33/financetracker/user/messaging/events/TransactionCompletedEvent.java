package com.team33.financetracker.user.messaging.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

/**
 * Shape of {@code transaction.completed} (spec §8.3) as it lands on the
 * {@code transaction.user.queue}. Field order matches what transaction-service
 * publishes; unknown fields are tolerated so the contract can evolve additively.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TransactionCompletedEvent(
        Long transactionId,
        Long userId,
        Long accountId,
        String category,
        String type,
        Double amount,
        LocalDateTime completedAt) {}
