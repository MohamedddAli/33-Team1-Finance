package com.team33.financetracker.reporting.saga.events;

public record ReportCompletedEvent(
        Long reportId,
        Long transactionId,
        Long userId,
        String reportType) {}
