package com.team33.financetracker.contracts;

public record UserTransactionSummaryDTO(Long totalTransactions, Long completedTransactions, Long voidedTransactions,
                                        Double totalIncome, Double totalExpenses) {}
