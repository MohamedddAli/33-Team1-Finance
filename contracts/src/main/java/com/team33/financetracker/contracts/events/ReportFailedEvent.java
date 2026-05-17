package com.team33.financetracker.contracts.events;

public record ReportFailedEvent(Long reportId, Long transactionId, Long userId, String reason) {}
