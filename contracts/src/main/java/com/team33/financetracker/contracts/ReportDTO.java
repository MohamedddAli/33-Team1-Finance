package com.team33.financetracker.contracts;

public record ReportDTO(Long id, Long userId, Long transactionId, String reportType, String status) {}
