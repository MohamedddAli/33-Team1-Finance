package com.team33.financetracker.budget.repository;

import java.math.BigDecimal;

public interface BudgetAnalyticsTotalsProjection {

    Long getTotalBudgets();

    BigDecimal getTotalBudgeted();

    BigDecimal getTotalSpent();

    BigDecimal getAverageUtilization();

    Long getExceededCount();

    Long getOverspentBudgets();
}
