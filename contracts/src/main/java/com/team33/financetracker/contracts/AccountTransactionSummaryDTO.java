package com.team33.financetracker.contracts;

public record AccountTransactionSummaryDTO(Double totalDeposits, Double totalWithdrawals, Double netChange,
                                           Long transactionCount) {}
