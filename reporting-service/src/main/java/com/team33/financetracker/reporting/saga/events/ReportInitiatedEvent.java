package com.team33.financetracker.reporting.saga.events;

public record ReportInitiatedEvent(
        Long reportId,
        Long transactionId,
        Long userId) {}
