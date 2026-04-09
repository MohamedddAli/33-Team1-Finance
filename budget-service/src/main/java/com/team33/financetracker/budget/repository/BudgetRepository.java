package com.team33.financetracker.budget.repository;

import com.team33.financetracker.budget.model.Budget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    @Query(value = """
            SELECT
                b.id AS budgetId,
                u.name AS userName,
                b.category AS category,
                b.budget_amount AS budgetAmount,
                b.spent_amount AS spentAmount,
                ROUND((((b.spent_amount - b.budget_amount) / NULLIF(b.budget_amount, 0)) * 100), 2) AS overspendPercentage,
                COALESCE((b.metadata ->> 'warningSent')::boolean, false) AS warningSent
            FROM budgets b
            JOIN users u ON u.id = b.user_id
            WHERE b.spent_amount > b.budget_amount
              AND b.budget_amount > 0
              AND (((b.spent_amount - b.budget_amount) / NULLIF(b.budget_amount, 0)) * 100) >= :minOverspend
              AND (
                    :warningNotSent = false
                    OR COALESCE(lower(b.metadata ->> 'warningSent'), 'false') = 'false'
              )
            ORDER BY overspendPercentage DESC, b.id ASC
            """, nativeQuery = true)
    List<OverspentBudgetProjection> findOverspentBudgets(
            @Param("minOverspend") BigDecimal minOverspend,
            @Param("warningNotSent") boolean warningNotSent
    );
}