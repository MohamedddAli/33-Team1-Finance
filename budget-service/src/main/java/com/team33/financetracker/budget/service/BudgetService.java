package com.team33.financetracker.budget.service;

import com.team33.financetracker.budget.dto.BudgetPerformanceDTO;

import java.time.LocalDate;

public interface BudgetService {

    BudgetPerformanceDTO getBudgetPerformanceSummary(Long userId, LocalDate startDate, LocalDate endDate);
}