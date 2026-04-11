package com.team33.financetracker.budget.repository;

import com.team33.financetracker.budget.entity.Budget;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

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
            WHERE CAST(created_at AS date) BETWEEN :startDate AND :endDate
              AND (:category IS NULL OR category = :category)
            ORDER BY created_at ASC
            """, nativeQuery = true)
    List<Budget> findBudgetHistory(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("category") String category
    );
}

