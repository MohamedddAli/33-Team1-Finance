package com.team33.financetracker.contracts.events;

public record ReportCompletedEvent(Long reportId, Long transactionId, Long userId, String reportType, Double pagesGenerated) {}
