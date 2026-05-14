package com.team33.financetracker.budget.repository;

import com.team33.financetracker.budget.model.Budget;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    @Query(value = """
            SELECT
                b.id AS budgetId,
                b.user_id AS userId,
                NULL AS userName,
                b.category AS category,
                b.budget_amount AS budgetAmount,
                b.spent_amount AS spentAmount,
                ROUND((((b.spent_amount - b.budget_amount) / NULLIF(b.budget_amount, 0)) * 100)::numeric, 2) AS overspendPercentage,
                COALESCE((b.metadata ->> 'warningSent')::boolean, false) AS warningSent
            FROM budgets b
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

    @Query(value = """
            SELECT
                b.id AS budgetId,
                b.user_id AS userId,
                b.category AS category,
                b.budget_amount AS budgetAmount,
                COALESCE(b.spent_amount, 0) AS spentAmount,
                ROUND(((COALESCE(b.spent_amount, 0) / NULLIF(b.budget_amount, 0)) * 100)::numeric, 2) AS percentUsed,
                COALESCE(b.budget_amount, 0) - COALESCE(b.spent_amount, 0) AS remainingAmount
            FROM budgets b
            WHERE b.budget_amount IS NOT NULL
              AND b.budget_amount <> 0
              AND (COALESCE(b.spent_amount, 0) / NULLIF(b.budget_amount, 0)) >= :threshold
              AND (:status IS NULL OR b.status = :status)
            ORDER BY (COALESCE(b.spent_amount, 0) / NULLIF(b.budget_amount, 0)) DESC,
                     b.created_at DESC
            """, nativeQuery = true)
    List<BudgetAlertProjection> findNearLimitBudgetAlerts(
            @Param("threshold") BigDecimal threshold,
            @Param("status") String status
    );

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

    @Query(value = """
            SELECT COUNT(*)
            FROM budgets
            WHERE created_at < :cutoff
              AND status IN ('COMPLETED', 'EXCEEDED')
            """, nativeQuery = true)
    long countPurgeableBudgets(@Param("cutoff") LocalDateTime cutoff);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            DELETE FROM budgets
            WHERE created_at < :cutoff
              AND status IN ('COMPLETED', 'EXCEEDED')
            """, nativeQuery = true)
    int purgeOldBudgets(@Param("cutoff") LocalDateTime cutoff);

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

    @Query(value = """
            SELECT *
            FROM budgets
            WHERE user_id = :userId
              AND category = :category
              AND status = 'ACTIVE'
            ORDER BY created_at DESC
            LIMIT 1
            """, nativeQuery = true)
    Optional<Budget> findMatchingActiveBudgetForTransaction(
            @Param("userId") Long userId,
            @Param("category") String category
    );

    @Query(value = """
            SELECT *
            FROM budgets
            WHERE user_id = :userId
              AND category = :category
              AND status IN ('ACTIVE', 'EXCEEDED')
            ORDER BY created_at DESC
            LIMIT 1
            """, nativeQuery = true)
    Optional<Budget> findLatestBudgetForRollback(
            @Param("userId") Long userId,
            @Param("category") String category
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE budgets
            SET spent_amount = COALESCE(spent_amount, 0) + :amount,
                status = CASE
                    WHEN COALESCE(spent_amount, 0) + :amount > budget_amount THEN 'EXCEEDED'
                    ELSE status
                END
            WHERE id = :budgetId
            """, nativeQuery = true)
    int applyTransactionCompleted(
            @Param("budgetId") Long budgetId,
            @Param("amount") Double amount
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE budgets
            SET spent_amount = GREATEST(COALESCE(spent_amount, 0) - :amount, 0),
                status = CASE
                    WHEN GREATEST(COALESCE(spent_amount, 0) - :amount, 0) <= budget_amount THEN 'ACTIVE'
                    ELSE status
                END
            WHERE id = :budgetId
            """, nativeQuery = true)
    int applyTransactionVoided(
            @Param("budgetId") Long budgetId,
            @Param("amount") Double amount
    );

    @Query(value = """
            SELECT *
            FROM budgets
            WHERE CAST(created_at AS date) BETWEEN :startDate AND :endDate
              AND (:category IS NULL OR category = :category)
            ORDER BY created_at ASC
            """, nativeQuery = true)
    List<Budget> findBudgetHistory(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("category") String category
    );

    long countByUserIdAndStatus(Long userId, com.team33.financetracker.budget.model.BudgetStatus status);

    @Query(value = """
            SELECT b.*
            FROM budgets b
            WHERE b.user_id = :userId
              AND (:startDate IS NULL OR b.end_date >= :startDate)
              AND (:endDate IS NULL OR b.start_date <= :endDate)
            """, nativeQuery = true)
    List<Budget> findBudgetsForSummary(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query(value = """
            SELECT
                COUNT(*) AS totalBudgets,
                CAST(COALESCE(SUM(b.budget_amount), 0) AS numeric) AS totalBudgeted,
                CAST(COALESCE(SUM(b.spent_amount), 0) AS numeric) AS totalSpent,
                CAST(COALESCE(AVG(CASE
                    WHEN b.budget_amount > 0 THEN (COALESCE(b.spent_amount, 0) / b.budget_amount) * 100
                    ELSE NULL
                END), 0) AS numeric) AS averageUtilization,
                COALESCE(SUM(CASE WHEN b.status = 'EXCEEDED' THEN 1 ELSE 0 END), 0) AS exceededCount,
                COALESCE(SUM(CASE WHEN COALESCE(b.spent_amount, 0) > b.budget_amount THEN 1 ELSE 0 END), 0) AS overspentBudgets
            FROM budgets b
            WHERE b.created_at BETWEEN :start AND :end
              AND (:userId IS NULL OR b.user_id = :userId)
            """, nativeQuery = true)
    BudgetAnalyticsTotalsProjection getBudgetAnalyticsTotals(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end,
            @Param("userId") Long userId
    );

    @Query(value = """
            SELECT
                b.status AS groupName,
                COUNT(*) AS groupCount
            FROM budgets b
            WHERE b.created_at BETWEEN :start AND :end
              AND (:userId IS NULL OR b.user_id = :userId)
            GROUP BY b.status
            ORDER BY b.status
            """, nativeQuery = true)
    List<BudgetGroupCountProjection> countBudgetsByStatus(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end,
            @Param("userId") Long userId
    );

    @Query(value = """
            SELECT
                b.period AS groupName,
                COUNT(*) AS groupCount
            FROM budgets b
            WHERE b.created_at BETWEEN :start AND :end
              AND (:userId IS NULL OR b.user_id = :userId)
            GROUP BY b.period
            ORDER BY b.period
            """, nativeQuery = true)
    List<BudgetGroupCountProjection> countBudgetsByPeriod(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end,
            @Param("userId") Long userId
    );
}
