package com.team33.financetracker.budget.service;

import com.team33.financetracker.budget.dto.BatchBudgetCreateRequest;
import com.team33.financetracker.budget.dto.BatchBudgetCreateResponse;
import com.team33.financetracker.budget.dto.BudgetAnalyticsDTO;
import com.team33.financetracker.budget.dto.BudgetPerformanceDTO;
import com.team33.financetracker.budget.dto.BudgetSummaryDTO;
import com.team33.financetracker.budget.dto.BudgetUsageDTO;
import com.team33.financetracker.budget.dto.BudgetUsageResponseDTO;
import com.team33.financetracker.budget.dto.NearLimitBudgetDto;
import com.team33.financetracker.budget.dto.OverspentBudgetDTO;
import com.team33.financetracker.budget.dto.PurgeBudgetResponseDto;
import com.team33.financetracker.budget.dto.RecordBudgetUsageRequest;
import com.team33.financetracker.budget.model.Budget;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface BudgetService {

    List<Budget> getAllBudgets();

    Budget getBudgetById(Long id);

    Budget createBudget(Budget budget);

    Budget updateBudget(Long id, Budget budget);

    void deleteBudget(Long id);

    BatchBudgetCreateResponse createBudgetsBatch(BatchBudgetCreateRequest request);

    List<Budget> findBudgetsByMetadata(String key, String operator, String value);

    List<Budget> findBudgetHistory(LocalDate startDate, LocalDate endDate, String category);

    List<OverspentBudgetDTO> findOverspentBudgets(BigDecimal minOverspend, boolean warningNotSent);

    BudgetPerformanceDTO getBudgetPerformanceSummary(Long userId, LocalDate startDate, LocalDate endDate);

    BudgetSummaryDTO getBudgetSummary(Long userId, LocalDate startDate, LocalDate endDate);

    int countActiveBudgetsForUser(Long userId);

    BudgetAnalyticsDTO getBudgetAnalytics(LocalDate startDate, LocalDate endDate, Long userId);

    List<BudgetUsageDTO> getBudgetUsageTimeline(Long budgetId, LocalDateTime startTime, LocalDateTime endTime);

    PurgeBudgetResponseDto purgeOldBudgets(int olderThanDays);

    Budget getActiveBudget(Long userId, String category);

    Budget updateBudgetMetadata(Long budgetId, Map<String, Object> incomingMetadata);

    List<NearLimitBudgetDto> findNearLimitBudgets(BigDecimal threshold, String status);

    BudgetUsageResponseDTO recordBudgetUsage(Long budgetId, RecordBudgetUsageRequest request);
}
