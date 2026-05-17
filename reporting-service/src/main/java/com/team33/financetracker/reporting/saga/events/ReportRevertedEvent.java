package com.team33.financetracker.reporting.saga.events;

public record ReportRevertedEvent(
        Long reportId,
        Long transactionId,
        Long userId) {}
