package com.team33.financetracker.user.messaging.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Shape of {@code transaction.voided} (spec §8.4). The {@code previousStatus}
 * field drives whether S1 rolls back a counter or merely records a new void.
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
