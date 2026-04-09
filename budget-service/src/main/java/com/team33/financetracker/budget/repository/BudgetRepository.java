package com.team33.financetracker.budget.repository;

import com.team33.financetracker.budget.model.Budget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    @Query(value = """
            SELECT
                COUNT(*) AS totalBudgets,
                COALESCE(SUM(budget_amount), 0) AS totalBudgeted,
                COALESCE(SUM(spent_amount), 0) AS totalSpent,
                COALESCE(AVG(CASE
                    WHEN budget_amount = 0 THEN 0
                    ELSE (spent_amount / budget_amount) * 100
                END), 0) AS averageUtilization,
                COALESCE(SUM(CASE WHEN status = 'EXCEEDED' THEN 1 ELSE 0 END), 0) AS exceededCount
            FROM budgets
            WHERE user_id = :userId
              AND start_date >= :startDate
              AND end_date <= :endDate
            """, nativeQuery = true)
    BudgetPerformanceProjection getBudgetPerformanceSummary(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}