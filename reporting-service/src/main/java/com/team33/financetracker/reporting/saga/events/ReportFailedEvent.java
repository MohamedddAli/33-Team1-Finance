package com.team33.financetracker.reporting.saga.events;

public record ReportFailedEvent(
        Long reportId,
        Long transactionId,
        Long userId,
        String errorMessage) {}
