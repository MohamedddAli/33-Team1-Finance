package com.team33.financetracker.transaction.events;

public record TransactionApprovedEvent(
        Long transactionId,
        Long accountId,
        Long toAccountId,
        String type,
        Double amount,
        Long approverId) {}
