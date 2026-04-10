package com.team33.financetracker.budget.service;

import com.team33.financetracker.budget.dto.PurgeBudgetResponseDto;
import com.team33.financetracker.budget.model.Budget;
import java.util.List;

public interface BudgetService {

    List<Budget> getAllBudgets();

    Budget getBudgetById(Long id);

    Budget createBudget(Budget budget);

    Budget updateBudget(Long id, Budget budget);

    void deleteBudget(Long id);

    PurgeBudgetResponseDto purgeOldBudgets(int olderThanDays);
}