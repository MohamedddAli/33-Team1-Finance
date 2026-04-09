package com.team33.financetracker.budget.service;

import com.team33.financetracker.budget.dto.PurgeBudgetResponseDto;

public interface BudgetService {

    PurgeBudgetResponseDto purgeOldBudgets(int olderThanDays);
}