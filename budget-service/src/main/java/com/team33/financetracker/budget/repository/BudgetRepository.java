package com.team33.financetracker.budget.repository;

import com.team33.financetracker.budget.model.Budget;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
}