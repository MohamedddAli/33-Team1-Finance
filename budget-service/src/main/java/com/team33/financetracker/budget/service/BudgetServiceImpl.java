package com.team33.financetracker.budget.service;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

import com.team33.financetracker.budget.dto.BatchBudgetCreateRequest;
import com.team33.financetracker.budget.dto.BatchBudgetCreateResponse;
import com.team33.financetracker.budget.dto.BatchBudgetItemRequest;
import com.team33.financetracker.budget.dto.BudgetPerformanceDTO;
import com.team33.financetracker.budget.dto.NearLimitBudgetDto;
import com.team33.financetracker.budget.dto.OverspentBudgetDTO;
import com.team33.financetracker.budget.dto.PurgeBudgetResponseDto;
import com.team33.financetracker.budget.exception.BadRequestException;
import com.team33.financetracker.budget.exception.ResourceNotFoundException;
import com.team33.financetracker.budget.model.Budget;
import com.team33.financetracker.budget.model.BudgetCategory;
import com.team33.financetracker.budget.model.BudgetPeriod;
import com.team33.financetracker.budget.model.BudgetStatus;
import com.team33.financetracker.budget.repository.BudgetAnalyticsRepository;
import com.team33.financetracker.budget.repository.BudgetPerformanceProjection;
import com.team33.financetracker.budget.repository.BudgetRepository;
import com.team33.financetracker.budget.repository.OverspentBudgetProjection;
import com.team33.financetracker.budget.repository.UserLookupRepository;
import com.team33.financetracker.budget.repository.UserQueryRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BudgetServiceImpl implements BudgetService {

    private static final Set<String> SUPPORTED_METADATA_OPERATORS = Set.of("eq", "gt", "lt");

    private final BudgetRepository budgetRepository;
    private final UserQueryRepository userQueryRepository;
    private final BudgetAnalyticsRepository budgetAnalyticsRepository;
    private final UserLookupRepository userLookupRepository;

    public BudgetServiceImpl(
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

    @Override
    @Transactional(readOnly = true)
    public List<Budget> getAllBudgets() {
        return budgetRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Budget getBudgetById(Long id) {
        return findBudgetOrThrow(id);
    }

    @Override
    @Transactional
    public Budget createBudget(Budget budget) {
        validateBudget(budget);
        if (budget.getSpentAmount() == null) {
            budget.setSpentAmount(0.0);
        }
        budget.setMetadata(defaultMetadata(budget.getMetadata()));
        return budgetRepository.save(budget);
    }

    @Override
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

    @Override
    @Transactional
    public void deleteBudget(Long id) {
        Budget budget = findBudgetOrThrow(id);
        budgetRepository.delete(budget);
    }

    @Override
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
            budget.setMetadata(defaultMetadata(item.metadata()));
            budgetsToCreate.add(budget);
        }

        List<Budget> createdBudgets = budgetRepository.saveAll(budgetsToCreate);
        return new BatchBudgetCreateResponse(createdBudgets.size());
    }

    @Override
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

    @Override
    @Transactional(readOnly = true)
    public List<Budget> findBudgetHistory(LocalDate startDate, LocalDate endDate, String category) {
        if (startDate == null || endDate == null) {
            throw new BadRequestException("startDate and endDate are required");
        }
        if (startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate must be on or before endDate");
        }

        String normalizedCategory = category == null || category.isBlank()
                ? null
                : category.trim().toUpperCase(Locale.ROOT);

        return budgetRepository.findBudgetHistory(startDate, endDate, normalizedCategory);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OverspentBudgetDTO> findOverspentBudgets(BigDecimal minOverspend, boolean warningNotSent) {
        if (minOverspend == null) {
            throw new BadRequestException("minOverspend is required");
        }
        if (minOverspend.signum() < 0) {
            throw new BadRequestException("minOverspend must be zero or greater");
        }

        return budgetRepository.findOverspentBudgets(minOverspend, warningNotSent).stream()
                .map(this::mapOverspentBudget)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BudgetPerformanceDTO getBudgetPerformanceSummary(Long userId, LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new BadRequestException("startDate and endDate are required");
        }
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

    @Override
    @Transactional
    public PurgeBudgetResponseDto purgeOldBudgets(int olderThanDays) {
        if (olderThanDays < 0) {
            throw new ResponseStatusException(BAD_REQUEST, "olderThanDays must be zero or greater");
        }

        LocalDateTime cutoff = LocalDateTime.now().minusDays(olderThanDays);
        long deletedCount = budgetRepository.countPurgeableBudgets(cutoff);
        if (deletedCount > 0) {
            budgetRepository.purgeOldBudgets(cutoff);
        }

        return new PurgeBudgetResponseDto(deletedCount);
    }

    @Override
    @Transactional(readOnly = true)
    public Budget getActiveBudget(Long userId, String category) {
        if (!userQueryRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User with id " + userId + " was not found");
        }

        return budgetRepository.findMostRecentActiveBudget(userId, category.trim().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No active budget found for user " + userId + " in category " + category
                ));
    }

    @Override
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

    @Override
    @Transactional(readOnly = true)
    public List<NearLimitBudgetDto> findNearLimitBudgets(BigDecimal threshold, String status) {
        return budgetAnalyticsRepository.findNearLimitBudgets(threshold, normalizeStatus(status));
    }

    private OverspentBudgetDTO mapOverspentBudget(OverspentBudgetProjection projection) {
        BigDecimal overspendPercentage = projection.getOverspendPercentage() == null
                ? BigDecimal.ZERO
                : projection.getOverspendPercentage();

        return new OverspentBudgetDTO(
                projection.getBudgetId(),
                projection.getUserName(),
                projection.getCategory(),
                defaultDecimal(projection.getBudgetAmount()),
                defaultDecimal(projection.getSpentAmount()),
                overspendPercentage.doubleValue(),
                Boolean.TRUE.equals(projection.getWarningSent())
        );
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

    private long defaultLong(Long value) {
        return value == null ? 0L : value;
    }

    private BigDecimal defaultDecimal(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private Map<String, Object> defaultMetadata(Map<String, Object> metadata) {
        return metadata == null ? new LinkedHashMap<>() : new LinkedHashMap<>(metadata);
    }
}
