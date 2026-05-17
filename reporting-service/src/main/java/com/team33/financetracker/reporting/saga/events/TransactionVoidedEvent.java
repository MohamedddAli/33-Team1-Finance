package com.team33.financetracker.reporting.saga.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Shape of {@code transaction.voided} as published by transaction-service
 * (spec §8.4). The {@code previousStatus} field tells consumers whether the
 * voided transaction ever reached a state that produced a side effect
 * worth reversing; on S5 we only need it to skip work when the void
 * pre-dates saga snapshot creation.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TransactionVoidedEvent(
        Long transactionId,
        Long userId,
        Long accountId,
        Long toAccountId,
        String category,
        String type,
        Double amount,
        String previousStatus,
        String reason) {}
