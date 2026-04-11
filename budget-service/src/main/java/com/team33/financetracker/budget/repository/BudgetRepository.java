package com.team33.financetracker.budget.repository;

import com.team33.financetracker.budget.model.Budget;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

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
import org.springframework.data.jpa.repository.JpaRepository;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
}
