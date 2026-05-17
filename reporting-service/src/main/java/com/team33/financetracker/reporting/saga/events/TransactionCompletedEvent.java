package com.team33.financetracker.reporting.saga.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

/**
 * Shape of {@code transaction.completed} as published by transaction-service
 * (spec §8.3). Field names and order match S3's record so Jackson can
 * deserialize without custom mapping; unknown fields are tolerated to keep
 * the contract loose enough for additive evolution.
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
