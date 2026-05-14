package com.team33.financetracker.budget.controller;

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
import com.team33.financetracker.budget.service.BudgetService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @GetMapping
    public List<Budget> getAllBudgets() {
        return budgetService.getAllBudgets();
    }

    @GetMapping("/analytics")
    public BudgetAnalyticsDTO getBudgetAnalytics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long userId
    ) {
        return budgetService.getBudgetAnalytics(startDate, endDate, userId);
    }

    @GetMapping("/{id}")
    public Budget getBudgetById(@PathVariable Long id) {
        return budgetService.getBudgetById(id);
    }

    @GetMapping("/{id}/usage")
    public List<BudgetUsageDTO> getBudgetUsageTimeline(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime
    ) {
        return budgetService.getBudgetUsageTimeline(id, startTime, endTime);
    }

    @PostMapping
    public ResponseEntity<Budget> createBudget(@RequestBody Budget budget) {
        return ResponseEntity.status(HttpStatus.CREATED).body(budgetService.createBudget(budget));
    }

    @PutMapping("/{id}")
    public Budget updateBudget(@PathVariable Long id, @RequestBody Budget budget) {
        return budgetService.updateBudget(id, budget);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBudget(@PathVariable Long id) {
        budgetService.deleteBudget(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/batch")
    public ResponseEntity<BatchBudgetCreateResponse> createBudgetsBatch(
            @RequestBody BatchBudgetCreateRequest request
    ) {
        BatchBudgetCreateResponse response = budgetService.createBudgetsBatch(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/metadata/search")
    public List<Budget> searchBudgetsByMetadata(
            @RequestParam String key,
            @RequestParam String operator,
            @RequestParam String value
    ) {
        return budgetService.findBudgetsByMetadata(key, operator, value);
    }

    @GetMapping("/history")
    public List<Budget> getBudgetHistory(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String category
    ) {
        return budgetService.findBudgetHistory(startDate, endDate, category);
    }

    @GetMapping("/overspent")
    public List<OverspentBudgetDTO> findOverspentBudgets(
            @RequestParam BigDecimal minOverspend,
            @RequestParam boolean warningNotSent
    ) {
        return budgetService.findOverspentBudgets(minOverspend, warningNotSent);
    }

    @GetMapping("/user/{userId}/summary")
    public BudgetSummaryDTO getBudgetSummary(
            @PathVariable Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return budgetService.getBudgetSummary(userId, startDate, endDate);
    }

    @GetMapping("/user/{userId}/active-count")
    public int countActiveBudgetsForUser(@PathVariable Long userId) {
        return budgetService.countActiveBudgetsForUser(userId);
    }

    @DeleteMapping("/purge")
    public PurgeBudgetResponseDto purgeOldBudgets(@RequestParam int olderThanDays) {
        return budgetService.purgeOldBudgets(olderThanDays);
    }

    @GetMapping("/user/{userId}/active")
    public Budget getActiveBudget(
            @PathVariable Long userId,
            @RequestParam String category
    ) {
        return budgetService.getActiveBudget(userId, category);
    }

    @PutMapping("/{budgetId}/metadata")
    public Budget updateBudgetMetadata(
            @PathVariable Long budgetId,
            @RequestBody(required = false) Map<String, Object> metadata
    ) {
        return budgetService.updateBudgetMetadata(budgetId, metadata);
    }

    @GetMapping("/near-limit")
    public List<NearLimitBudgetDto> getNearLimitBudgets(
            @RequestParam BigDecimal threshold,
            @RequestParam(required = false) String status
    ) {
        return budgetService.findNearLimitBudgets(threshold, status);
    }

    @PostMapping("/{id}/usage")
    public ResponseEntity<BudgetUsageResponseDTO> recordBudgetUsage(
            @PathVariable Long id,
            @RequestBody RecordBudgetUsageRequest request
    ) {
        BudgetUsageResponseDTO response = budgetService.recordBudgetUsage(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
