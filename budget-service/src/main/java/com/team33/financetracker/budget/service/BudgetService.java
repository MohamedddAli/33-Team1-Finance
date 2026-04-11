package com.team33.financetracker.budget.service;

import com.team33.financetracker.budget.dto.OverspentBudgetDTO;
import com.team33.financetracker.budget.dto.BatchBudgetCreateRequest;
import com.team33.financetracker.budget.dto.BatchBudgetCreateResponse;
import com.team33.financetracker.budget.dto.BatchBudgetItemRequest;
import com.team33.financetracker.budget.dto.PurgeBudgetResponseDto;
import com.team33.financetracker.budget.dto.BudgetPerformanceDTO;
import com.team33.financetracker.budget.dto.NearLimitBudgetDto;
import com.team33.financetracker.budget.exception.BadRequestException;
import com.team33.financetracker.budget.exception.ResourceNotFoundException;
import com.team33.financetracker.budget.model.Budget;
import com.team33.financetracker.budget.model.BudgetCategory;
import com.team33.financetracker.budget.model.BudgetPeriod;
import com.team33.financetracker.budget.model.BudgetStatus;
import com.team33.financetracker.budget.repository.BudgetAnalyticsRepository;
import com.team33.financetracker.budget.repository.BudgetRepository;
import com.team33.financetracker.budget.repository.UserQueryRepository;
import com.team33.financetracker.budget.repository.UserLookupRepository;
import com.team33.financetracker.budget.repository.BudgetPerformanceProjection;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface BudgetService {

    private static final Set<String> SUPPORTED_METADATA_OPERATORS = Set.of("eq", "gt", "lt");

    private final BudgetRepository budgetRepository;
    private final UserQueryRepository userQueryRepository;
    private final BudgetAnalyticsRepository budgetAnalyticsRepository;
    private final UserLookupRepository userLookupRepository;

    public BudgetService(
            BudgetRepository budgetRepository,
            UserQueryRepository userQueryRepository,
            BudgetAnalyticsRepository budgetAnalyticsRepository,
            UserLookupRepository userLookupRepository
    ) {
        this.budgetRepository = budgetRepository;
        this.userQueryRepository = userQueryRepository;
        this.budgetAnalyticsRepository = budgetAnalyticsRepository;
        this.userLookupRepository = userLookupRepository;
    }

    Budget createBudget(Budget budget);

    Budget updateBudget(Long id, Budget budget);

    void deleteBudget(Long id);

    PurgeBudgetResponseDto purgeOldBudgets(int olderThanDays);
}
    @Transactional
    public Budget updateBudget(Long id, Budget budget) {
        validateBudget(budget);
        Budget existingBudget = findBudgetOrThrow(id);
        existingBudget.setUserId(budget.getUserId());
        existingBudget.setCategory(budget.getCategory());
        existingBudget.setBudgetAmount(budget.getBudgetAmount());
        existingBudget.setSpentAmount(budget.getSpentAmount() == null ? 0.0 : budget.getSpentAmount());
        existingBudget.setPeriod(budget.getPeriod());
        existingBudget.setStartDate(budget.getStartDate());
        existingBudget.setEndDate(budget.getEndDate());
        existingBudget.setStatus(budget.getStatus());
        existingBudget.setMetadata(defaultMetadata(budget.getMetadata()));
        return budgetRepository.save(existingBudget);
    }

    @Transactional
    public void deleteBudget(Long id) {
        Budget budget = findBudgetOrThrow(id);
        budgetRepository.delete(budget);
    }

    @Transactional(readOnly = true)
    public BudgetPerformanceDTO getBudgetPerformanceSummary(Long userId, LocalDate startDate, LocalDate endDate) {
        if (startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate must be on or before endDate");
        }

        if (!userLookupRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found with id " + userId);
        }

        BudgetPerformanceProjection summary = budgetRepository.getBudgetPerformanceSummary(userId, startDate, endDate);
        BigDecimal averageUtilization = summary.getAverageUtilization() == null
                ? BigDecimal.ZERO
                : summary.getAverageUtilization().setScale(1, RoundingMode.HALF_UP);

        return new BudgetPerformanceDTO(
                userId,
                defaultLong(summary.getTotalBudgets()),
                defaultDecimal(summary.getTotalBudgeted()),
                defaultDecimal(summary.getTotalSpent()),
                averageUtilization.doubleValue(),
                defaultLong(summary.getExceededCount())
        );
    }

    private long defaultLong(Long value) {
        return value == null ? 0L : value;
    }

    private BigDecimal defaultDecimal(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    @Transactional
    public BatchBudgetCreateResponse createBudgetsBatch(BatchBudgetCreateRequest request) {
        validateBatchRequest(request);

        Long userId = request.userId();
        if (!userQueryRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User with id " + userId + " was not found");
        }

        List<Budget> budgetsToCreate = new ArrayList<>();
        for (BatchBudgetItemRequest item : request.budgets()) {
            validateBudgetItem(item);

            Budget budget = new Budget();
            budget.setUserId(userId);
            budget.setCategory(BudgetCategory.valueOf(item.category().trim().toUpperCase(Locale.ROOT)));
            budget.setBudgetAmount(item.budgetAmount().doubleValue());
            budget.setSpentAmount(0.0);
            budget.setPeriod(BudgetPeriod.valueOf(item.period().trim().toUpperCase(Locale.ROOT)));
            budget.setStartDate(item.startDate());
            budget.setEndDate(item.endDate());
            budget.setStatus(BudgetStatus.ACTIVE);
            budget.setMetadata(item.metadata());
            budgetsToCreate.add(budget);
        }

        List<Budget> createdBudgets = budgetRepository.saveAll(budgetsToCreate);
        return new BatchBudgetCreateResponse(createdBudgets.size());
    }

    @Transactional(readOnly = true)
    public Budget getActiveBudget(Long userId, String category) {
        if (!userQueryRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User with id " + userId + " was not found");
        }

        return budgetRepository.findMostRecentActiveBudget(userId, category.trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No active budget found for user " + userId + " in category " + category
                ));
    }

    @Transactional
    public Budget updateBudgetMetadata(Long budgetId, Map<String, Object> incomingMetadata) {
        Budget budget = findBudgetOrThrow(budgetId);

        Map<String, Object> mergedMetadata = new LinkedHashMap<>();
        if (budget.getMetadata() != null) {
            mergedMetadata.putAll(budget.getMetadata());
        }

        if (incomingMetadata != null) {
            mergedMetadata.putAll(incomingMetadata);
        }

        budget.setMetadata(mergedMetadata);
        return budgetRepository.save(budget);
    }

    @Transactional(readOnly = true)
    public List<NearLimitBudgetDto> findNearLimitBudgets(BigDecimal threshold, String status) {
        return budgetAnalyticsRepository.findNearLimitBudgets(threshold, normalizeStatus(status));
    }

    @Transactional(readOnly = true)
    public List<Budget> findBudgetsByMetadata(String key, String operator, String value) {
        if (key == null || key.isBlank()) {
            throw new BadRequestException("key is required");
        }

        if (value == null || value.isBlank()) {
            throw new BadRequestException("value is required");
        }

        String normalizedOperator = normalizeMetadataOperator(operator);
        if ("gt".equals(normalizedOperator) || "lt".equals(normalizedOperator)) {
            validateNumericValue(value);
        }

        return budgetAnalyticsRepository.findBudgetsByMetadata(key.trim(), normalizedOperator, value.trim());
    }

    private Budget findBudgetOrThrow(Long id) {
        return budgetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Budget with id " + id + " was not found"));
    }

    private void validateBatchRequest(BatchBudgetCreateRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }

        if (request.userId() == null) {
            throw new BadRequestException("userId is required");
        }

        if (request.budgets() == null || request.budgets().isEmpty()) {
            throw new BadRequestException("At least one budget is required");
        }
    }

    private void validateBudgetItem(BatchBudgetItemRequest item) {
        if (item == null) {
            throw new BadRequestException("Budget item is required");
        }

        if (item.category() == null || item.category().isBlank()) {
            throw new BadRequestException("Budget category is required");
        }

        if (item.period() == null || item.period().isBlank()) {
            throw new BadRequestException("Budget period is required");
        }

        if (item.budgetAmount() == null || item.budgetAmount().signum() <= 0) {
            throw new BadRequestException("budgetAmount must be positive");
        }

        LocalDate startDate = item.startDate();
        LocalDate endDate = item.endDate();
        if (startDate == null || endDate == null) {
            throw new BadRequestException("startDate and endDate are required");
        }

        if (!startDate.isBefore(endDate)) {
            throw new BadRequestException("startDate must be before endDate");
        }
    }

    private void validateBudget(Budget budget) {
        if (budget == null) {
            throw new BadRequestException("Request body is required");
        }
        if (budget.getUserId() == null) {
            throw new BadRequestException("userId is required");
        }
        if (budget.getCategory() == null) {
            throw new BadRequestException("category is required");
        }
        if (budget.getBudgetAmount() == null || budget.getBudgetAmount() <= 0) {
            throw new BadRequestException("budgetAmount must be positive");
        }
        if (budget.getSpentAmount() != null && budget.getSpentAmount() < 0) {
            throw new BadRequestException("spentAmount must be zero or greater");
        }
        if (budget.getPeriod() == null) {
            throw new BadRequestException("period is required");
        }
        if (budget.getStartDate() == null) {
            throw new BadRequestException("startDate is required");
        }
        if (budget.getEndDate() == null) {
            throw new BadRequestException("endDate is required");
        }
        if (budget.getStartDate().isAfter(budget.getEndDate())) {
            throw new BadRequestException("startDate must be before or equal to endDate");
        }
        if (budget.getStatus() == null) {
            throw new BadRequestException("status is required");
        }
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }

        return status.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeMetadataOperator(String operator) {
        if (operator == null || operator.isBlank()) {
            throw new BadRequestException("operator is required");
        }

        String normalizedOperator = operator.trim().toLowerCase(Locale.ROOT);
        if (!SUPPORTED_METADATA_OPERATORS.contains(normalizedOperator)) {
            throw new BadRequestException("operator must be one of: eq, gt, lt");
        }

        return normalizedOperator;
    }

    private void validateNumericValue(String value) {
        try {
            new BigDecimal(value.trim());
        } catch (NumberFormatException exception) {
            throw new BadRequestException("value must be numeric for gt/lt operator");
        }
    }

    private Map<String, Object> defaultMetadata(Map<String, Object> metadata) {
        return metadata == null ? new LinkedHashMap<>() : metadata;
    }
}
