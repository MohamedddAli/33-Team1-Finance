package com.team33.financetracker.contracts.events;

public record ReportInitiatedEvent(Long reportId, Long transactionId, Long userId) {}
