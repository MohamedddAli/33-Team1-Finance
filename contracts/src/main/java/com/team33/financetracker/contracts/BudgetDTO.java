package com.team33.financetracker.contracts;

public record BudgetDTO(Long id, Long userId, String category, String status, Double budgetAmount, Double spentAmount) {}
