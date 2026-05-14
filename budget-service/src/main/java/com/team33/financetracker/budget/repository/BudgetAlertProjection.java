package com.team33.financetracker.budget.repository;

import java.math.BigDecimal;

public interface BudgetAlertProjection {

    Long getBudgetId();

    Long getUserId();

    String getCategory();

    BigDecimal getBudgetAmount();

    BigDecimal getSpentAmount();

    BigDecimal getPercentUsed();

    BigDecimal getRemainingAmount();
}
