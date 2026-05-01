package com.team33.financetracker.budget.repository;

import java.math.BigDecimal;

public interface BudgetPerformanceProjection {

    Long getTotalBudgets();

    BigDecimal getTotalBudgeted();

    BigDecimal getTotalSpent();

    BigDecimal getAverageUtilization();

    Long getExceededCount();
}