package com.team33.financetracker.budget.repository;

import com.team33.financetracker.budget.model.Budget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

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
}