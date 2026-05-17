package com.team33.financetracker.budget.repository;

import java.math.BigDecimal;

public interface OverspentBudgetProjection {

    Long getBudgetId();

    Long getUserId();

    String getUserName();

    String getCategory();

    BigDecimal getBudgetAmount();

    BigDecimal getSpentAmount();

    BigDecimal getOverspendPercentage();

    Boolean getWarningSent();
}
