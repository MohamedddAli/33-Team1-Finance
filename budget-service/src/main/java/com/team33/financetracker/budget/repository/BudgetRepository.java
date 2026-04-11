package com.team33.financetracker.budget.repository;

import com.team33.financetracker.budget.model.Budget;
import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
            @Param("minOverspend") Double minOverspend,
            @Param("warningNotSent") boolean warningNotSent
    );

    @Query(value = """
            SELECT *
            FROM budgets
            WHERE user_id = :userId
              AND category = :category
              AND status = 'ACTIVE'
            ORDER BY created_at DESC
            LIMIT 1
            """, nativeQuery = true)
    Optional<Budget> findMostRecentActiveBudget(
            @Param("userId") Long userId,
            @Param("category") String category
    );
}
