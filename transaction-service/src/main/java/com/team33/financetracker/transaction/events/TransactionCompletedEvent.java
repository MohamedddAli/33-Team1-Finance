package com.team33.financetracker.transaction.events;

import java.time.LocalDateTime;

public record TransactionCompletedEvent(
        Long transactionId,
        Long userId,
        Long accountId,
        String category,
        String type,
        Double amount,
        LocalDateTime completedAt
) {}
