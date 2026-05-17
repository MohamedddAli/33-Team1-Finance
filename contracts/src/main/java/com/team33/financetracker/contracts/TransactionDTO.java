package com.team33.financetracker.contracts;

import java.time.LocalDateTime;

public record TransactionDTO(Long id, Long userId, Long accountId, Long toAccountId, Long approverId,
                             String category, String type, String status, Double amount,
                             LocalDateTime transactionDate, LocalDateTime completedAt) {}
