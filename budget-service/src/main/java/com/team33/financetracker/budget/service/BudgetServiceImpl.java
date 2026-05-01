package com.team33.financetracker.budget.service;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

import com.team33.financetracker.budget.adapter.BudgetUsageEventAdapter;
import com.team33.financetracker.budget.cache.RedisCacheService;
import com.team33.financetracker.budget.dto.BatchBudgetCreateRequest;
import com.team33.financetracker.budget.dto.BatchBudgetCreateResponse;
import com.team33.financetracker.budget.dto.BatchBudgetItemRequest;
import com.team33.financetracker.budget.dto.BudgetAnalyticsDTO;
import com.team33.financetracker.budget.dto.BudgetPerformanceDTO;
import com.team33.financetracker.budget.dto.BudgetUsageDTO;
import com.team33.financetracker.budget.dto.BudgetUsageResponseDTO;
import com.team33.financetracker.budget.dto.NearLimitBudgetDto;
import com.team33.financetracker.budget.dto.OverspentBudgetDTO;
import com.team33.financetracker.budget.dto.PurgeBudgetResponseDto;
import com.team33.financetracker.budget.dto.RecordBudgetUsageRequest;
import com.team33.financetracker.budget.exception.BadRequestException;
import com.team33.financetracker.budget.exception.ResourceNotFoundException;
import com.team33.financetracker.budget.model.Budget;
import com.team33.financetracker.budget.model.BudgetCategory;
import com.team33.financetracker.budget.model.BudgetPeriod;
import com.team33.financetracker.budget.model.BudgetStatus;
import com.team33.financetracker.budget.model.cassandra.BudgetUsageEvent;
import com.team33.financetracker.budget.model.cassandra.BudgetUsageEventKey;
import com.team33.financetracker.budget.observer.BudgetEventPublisher;
import com.team33.financetracker.budget.repository.BudgetAnalyticsTotalsProjection;
import com.team33.financetracker.budget.repository.BudgetAnalyticsRepository;
import com.team33.financetracker.budget.repository.BudgetGroupCountProjection;
import com.team33.financetracker.budget.repository.BudgetPerformanceProjection;
import com.team33.financetracker.budget.repository.BudgetRepository;
import com.team33.financetracker.budget.repository.OverspentBudgetProjection;
import com.team33.financetracker.budget.repository.UserLookupRepository;
import com.team33.financetracker.budget.repository.UserQueryRepository;
import com.team33.financetracker.budget.repository.cassandra.BudgetUsageEventRepository;
import com.team33.financetracker.budget.security.CurrentUserProvider;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BudgetServiceImpl implements BudgetService {

    private static final Set<String> SUPPORTED_METADATA_OPERATORS = Set.of("eq", "gt", "lt");
    private static final Duration BUDGET_DETAIL_CACHE_TTL = Duration.ofMinutes(15);
    private static final Duration FEATURE_CACHE_TTL = Duration.ofMinutes(10);
    private static final Duration S4_F12_CACHE_TTL = Duration.ofMinutes(5);
    private static final String ACTION_BUDGET_CREATED = "BUDGET_CREATED";
    private static final String ACTION_BUDGET_UPDATED = "BUDGET_UPDATED";
    private static final String ACTION_BUDGET_DELETED = "BUDGET_DELETED";
    private static final String ACTION_METADATA_UPDATED = "METADATA_UPDATED";
    private static final String ACTION_BATCH_CREATED = "BATCH_CREATED";
    private static final String ACTION_PURGED = "PURGED";
    private static final String ACTION_ANALYTICS_VIEWED = "ANALYTICS_VIEWED";
    private static final String ACTION_USAGE_RECORDED = "USAGE_RECORDED";

    private final BudgetRepository budgetRepository;
    private final UserQueryRepository userQueryRepository;
    private final BudgetAnalyticsRepository budgetAnalyticsRepository;
    private final UserLookupRepository userLookupRepository;
    private final BudgetEventPublisher budgetEventPublisher;
    private final RedisCacheService redisCacheService;
    private final CurrentUserProvider currentUserProvider;
    private final BudgetUsageEventRepository budgetUsageEventRepository;
    private final BudgetUsageEventAdapter budgetUsageEventAdapter;
    private final boolean enforceAuthorization;

    @Autowired
    public BudgetServiceImpl(
            BudgetRepository budgetRepository,
            UserQueryRepository userQueryRepository,
            BudgetAnalyticsRepository budgetAnalyticsRepository,
            UserLookupRepository userLookupRepository,
            BudgetEventPublisher budgetEventPublisher,
            RedisCacheService redisCacheService,
            CurrentUserProvider currentUserProvider,
            BudgetUsageEventRepository budgetUsageEventRepository,
            BudgetUsageEventAdapter budgetUsageEventAdapter
    ) {
        this(
                budgetRepository,
                userQueryRepository,
                budgetAnalyticsRepository,
                userLookupRepository,
                budgetEventPublisher,
                redisCacheService,
                currentUserProvider,
                budgetUsageEventRepository,
                budgetUsageEventAdapter,
                true
        );
    }

    public BudgetServiceImpl(
            BudgetRepository budgetRepository,
            UserQueryRepository userQueryRepository,
            BudgetAnalyticsRepository budgetAnalyticsRepository,
            UserLookupRepository userLookupRepository
    ) {
        this(
                budgetRepository,
                userQueryRepository,
                budgetAnalyticsRepository,
                userLookupRepository,
                null,
                null,
                null,
                null,
                null,
                false
        );
    }

    private BudgetServiceImpl(
            BudgetRepository budgetRepository,
            UserQueryRepository userQueryRepository,
            BudgetAnalyticsRepository budgetAnalyticsRepository,
            UserLookupRepository userLookupRepository,
            BudgetEventPublisher budgetEventPublisher,
            RedisCacheService redisCacheService,
            CurrentUserProvider currentUserProvider,
            BudgetUsageEventRepository budgetUsageEventRepository,
            BudgetUsageEventAdapter budgetUsageEventAdapter,
            boolean enforceAuthorization
    ) {
        this.budgetRepository = budgetRepository;
        this.userQueryRepository = userQueryRepository;
        this.budgetAnalyticsRepository = budgetAnalyticsRepository;
        this.userLookupRepository = userLookupRepository;
        this.budgetEventPublisher = budgetEventPublisher;
        this.redisCacheService = redisCacheService;
        this.currentUserProvider = currentUserProvider;
        this.budgetUsageEventRepository = budgetUsageEventRepository;
        this.budgetUsageEventAdapter = budgetUsageEventAdapter;
        this.enforceAuthorization = enforceAuthorization;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Budget> getAllBudgets() {
        return budgetRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Budget getBudgetById(Long id) {
        String cacheKey = RedisCacheService.BUDGET_DETAIL_PREFIX + id;
        Budget cachedBudget = cacheGet(cacheKey, Budget.class);
        if (cachedBudget != null) {
            return cachedBudget;
        }

        Budget budget = findBudgetOrThrow(id);
        cachePut(cacheKey, budget, BUDGET_DETAIL_CACHE_TTL);
        return budget;
    }

    @Override
    @Transactional
    public Budget createBudget(Budget budget) {
        validateBudget(budget);
        if (budget.getSpentAmount() == null) {
            budget.setSpentAmount(0.0);
        }
        budget.setMetadata(defaultMetadata(budget.getMetadata()));
        Budget savedBudget = budgetRepository.save(budget);
        notifyBudgetEvent(ACTION_BUDGET_CREATED, budgetDetails(savedBudget));
        invalidateAfterBudgetWrite(savedBudget.getId());
        return savedBudget;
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
        Budget savedBudget = budgetRepository.save(existingBudget);
        notifyBudgetEvent(ACTION_BUDGET_UPDATED, budgetDetails(savedBudget));
        invalidateAfterBudgetWrite(savedBudget.getId());
        return savedBudget;
    }

    @Override
    @Transactional
    public void deleteBudget(Long id) {
        Budget budget = findBudgetOrThrow(id);
        budgetRepository.delete(budget);
        notifyBudgetEvent(ACTION_BUDGET_DELETED, budgetDetails(budget));
        invalidateAfterBudgetWrite(id);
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
        notifyBudgetEvent(ACTION_BATCH_CREATED, Map.of(
                "userId", userId,
                "createdCount", createdBudgets.size(),
                "budgetIds", createdBudgets.stream().map(Budget::getId).toList()
        ));
        invalidateAllFeatureCaches();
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

        String cacheKey = cacheKey(
                RedisCacheService.S4_F9_PREFIX,
                "minOverspend=" + minOverspend.stripTrailingZeros().toPlainString()
                        + "|warningNotSent=" + warningNotSent
        );
        OverspentBudgetDTO[] cachedBudgets = cacheGet(cacheKey, OverspentBudgetDTO[].class);
        if (cachedBudgets != null) {
            return Arrays.asList(cachedBudgets);
        }

        List<OverspentBudgetDTO> overspentBudgets = budgetRepository.findOverspentBudgets(minOverspend, warningNotSent).stream()
                .map(this::mapOverspentBudget)
                .toList();
        cachePut(cacheKey, overspentBudgets, FEATURE_CACHE_TTL);
        return overspentBudgets;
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
        requireOwnerOrAdmin(userId);
        if (!userLookupRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found with id " + userId);
        }

        String cacheKey = cacheKey(
                RedisCacheService.S4_F8_PREFIX,
                "userId=" + userId + "|startDate=" + startDate + "|endDate=" + endDate
        );
        BudgetPerformanceDTO cachedSummary = cacheGet(cacheKey, BudgetPerformanceDTO.class);
        if (cachedSummary != null) {
            return cachedSummary;
        }

        BudgetPerformanceProjection summary = budgetRepository.getBudgetPerformanceSummary(userId, startDate, endDate);
        BigDecimal averageUtilization = summary == null || summary.getAverageUtilization() == null
                ? BigDecimal.ZERO
                : summary.getAverageUtilization().setScale(1, RoundingMode.HALF_UP);

        BudgetPerformanceDTO performanceSummary = BudgetPerformanceDTO.builder()
                .userId(userId)
                .totalBudgets(summary == null ? 0L : defaultLong(summary.getTotalBudgets()))
                .totalBudgeted(summary == null ? BigDecimal.ZERO : defaultDecimal(summary.getTotalBudgeted()))
                .totalSpent(summary == null ? BigDecimal.ZERO : defaultDecimal(summary.getTotalSpent()))
                .averageUtilization(averageUtilization.doubleValue())
                .exceededCount(summary == null ? 0L : defaultLong(summary.getExceededCount()))
                .build();
        cachePut(cacheKey, performanceSummary, FEATURE_CACHE_TTL);
        return performanceSummary;
    }

    @Override
    @Transactional(readOnly = true)
    public BudgetAnalyticsDTO getBudgetAnalytics(LocalDate startDate, LocalDate endDate, Long userId) {
        if (startDate == null || endDate == null) {
            throw new BadRequestException("startDate and endDate are required");
        }
        if (startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate must be on or before endDate");
        }

        Long requestedByUserId = currentUserIdOrNull();
        String requesterRole = currentUserRoleOrNull();
        boolean globalReport = userId == null;
        boolean adminView = "ADMIN".equalsIgnoreCase(requesterRole);

        if (globalReport) {
            requireAdmin();
        } else {
            if (!budgetRepository.existsUserById(userId)) {
                throw new ResourceNotFoundException("User not found with id " + userId);
            }
            requireOwnerOrAdmin(userId);
        }

        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(23, 59, 59, 999_999_999);
        notifyBudgetEvent(ACTION_ANALYTICS_VIEWED, analyticsEventDetails(
                startDate,
                endDate,
                userId,
                requestedByUserId,
                adminView,
                globalReport
        ));

        String cacheKey = cacheKey(
                RedisCacheService.S4_F10_PREFIX,
                "startDate=" + startDate
                        + "|endDate=" + endDate
                        + "|userId=" + (userId == null ? "GLOBAL" : userId)
                        + "|requesterRole=" + (requesterRole == null ? "UNKNOWN" : requesterRole)
        );
        BudgetAnalyticsDTO cachedAnalytics = cacheGet(cacheKey, BudgetAnalyticsDTO.class);
        if (cachedAnalytics != null) {
            return cachedAnalytics;
        }

        BudgetAnalyticsTotalsProjection totals = budgetRepository.getBudgetAnalyticsTotals(start, end, userId);
        BudgetAnalyticsDTO analytics = BudgetAnalyticsDTO.builder()
                .totalBudgets(totals == null ? 0L : defaultLong(totals.getTotalBudgets()))
                .totalBudgeted(totals == null ? 0.0 : defaultDouble(totals.getTotalBudgeted()))
                .totalSpent(totals == null ? 0.0 : defaultDouble(totals.getTotalSpent()))
                .averageUtilization(totals == null ? 0.0 : roundedDouble(totals.getAverageUtilization()))
                .exceededCount(totals == null ? 0L : defaultLong(totals.getExceededCount()))
                .budgetsByStatus(groupCountsToMap(budgetRepository.countBudgetsByStatus(start, end, userId)))
                .budgetsByPeriod(groupCountsToMap(budgetRepository.countBudgetsByPeriod(start, end, userId)))
                .overspentBudgets(totals == null ? 0L : defaultLong(totals.getOverspentBudgets()))
                .build();
        cachePut(cacheKey, analytics, FEATURE_CACHE_TTL);
        return analytics;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BudgetUsageDTO> getBudgetUsageTimeline(Long budgetId, LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime != null && endTime != null && startTime.isAfter(endTime)) {
            throw new BadRequestException("startTime must be on or before endTime");
        }

        Budget budget = findBudgetOrThrow(budgetId);
        requireOwnerOrAdmin(budget.getUserId());

        String cacheKey = cacheKey(
                RedisCacheService.S4_F12_PREFIX + budgetId + "::",
                "budgetId=" + budgetId
                        + "|startTime=" + (startTime == null ? "null" : startTime)
                        + "|endTime=" + (endTime == null ? "null" : endTime)
        );
        BudgetUsageDTO[] cachedUsage = cacheGet(cacheKey, BudgetUsageDTO[].class);
        if (cachedUsage != null) {
            return Arrays.asList(cachedUsage);
        }

        Instant startInstant = startTime == null ? null : startTime.toInstant(ZoneOffset.UTC);
        Instant endInstant = endTime == null ? null : endTime.toInstant(ZoneOffset.UTC);
        List<BudgetUsageDTO> timeline = budgetUsageEventRepository.findByBudgetId(budgetId).stream()
                .filter(event -> isWithinUsageRange(event, startInstant, endInstant))
                .sorted(Comparator.comparing(BudgetUsageEvent::getTimestamp).reversed())
                .map(budgetUsageEventAdapter::adapt)
                .toList();

        cachePut(cacheKey, timeline, S4_F12_CACHE_TTL);
        return timeline;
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

        notifyBudgetEvent(ACTION_PURGED, Map.of(
                "olderThanDays", olderThanDays,
                "cutoff", cutoff,
                "deletedCount", deletedCount
        ));
        invalidateAllFeatureCaches();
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
        Budget savedBudget = budgetRepository.save(budget);
        notifyBudgetEvent(ACTION_METADATA_UPDATED, Map.of(
                "budgetId", savedBudget.getId(),
                "userId", savedBudget.getUserId(),
                "metadata", savedBudget.getMetadata()
        ));
        invalidateAfterBudgetWrite(savedBudget.getId());
        return savedBudget;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NearLimitBudgetDto> findNearLimitBudgets(BigDecimal threshold, String status) {
        return budgetAnalyticsRepository.findNearLimitBudgets(threshold, normalizeStatus(status));
    }

    @Override
    @Transactional
    public BudgetUsageResponseDTO recordBudgetUsage(Long budgetId, RecordBudgetUsageRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        if (request.spentAmount() == null) {
            throw new BadRequestException("spentAmount is required");
        }
        if (request.spentAmount() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "spentAmount must be >= 0");
        }

        Budget budget = findBudgetOrThrow(budgetId);
        requireOwnerOrAdmin(budget.getUserId());

        Double spentAmount = request.spentAmount();
        Double budgetAmount = budget.getBudgetAmount();
        Double remainingAmount = Math.max(0.0, budgetAmount - spentAmount);

        Double percentUsed = 0.0;
        if (budgetAmount != null && budgetAmount > 0) {
            percentUsed = (spentAmount / budgetAmount) * 100.0;
        }

        String category = budget.getCategory() == null ? null : budget.getCategory().name();
        Instant timestamp = Instant.now();

        BudgetUsageEventKey key = new BudgetUsageEventKey(budgetId, timestamp);
        BudgetUsageEvent event = new BudgetUsageEvent(
                key,
                spentAmount,
                remainingAmount,
                percentUsed,
                category,
                request.notes()
        );
        budgetUsageEventRepository.save(event);

        Map<String, Object> eventDetails = new LinkedHashMap<>();
        eventDetails.put("budgetId", budgetId);
        eventDetails.put("spentAmount", spentAmount);
        eventDetails.put("remainingAmount", remainingAmount);
        eventDetails.put("percentUsed", percentUsed);
        eventDetails.put("category", category);
        eventDetails.put("notes", request.notes());
        eventDetails.put("recordedByUserId", currentUserIdOrNull());

        notifyBudgetEvent(ACTION_USAGE_RECORDED, eventDetails);

        if (redisCacheService != null) {
            try {
                redisCacheService.evictPattern("budget-service::S4-F12::" + budgetId + "*");
                redisCacheService.evictPattern("budget-service::S4-F10::*");
            } catch (RuntimeException e) {
                org.slf4j.LoggerFactory.getLogger(BudgetServiceImpl.class)
                        .warn("Redis invalidation failed", e);
            }
        }

        return new BudgetUsageResponseDTO(
                budgetId,
                timestamp,
                spentAmount,
                remainingAmount,
                percentUsed,
                category,
                request.notes()
        );
    }

    private OverspentBudgetDTO mapOverspentBudget(OverspentBudgetProjection projection) {
        BigDecimal overspendPercentage = projection.getOverspendPercentage() == null
                ? BigDecimal.ZERO
                : projection.getOverspendPercentage();

        return OverspentBudgetDTO.builder()
                .budgetId(projection.getBudgetId())
                .userName(projection.getUserName())
                .category(projection.getCategory())
                .budgetAmount(defaultDecimal(projection.getBudgetAmount()))
                .spentAmount(defaultDecimal(projection.getSpentAmount()))
                .overspendPercentage(overspendPercentage.doubleValue())
                .warningSent(Boolean.TRUE.equals(projection.getWarningSent()))
                .build();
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

    private double defaultDouble(BigDecimal value) {
        return value == null ? 0.0 : value.doubleValue();
    }

    private double roundedDouble(BigDecimal value) {
        return value == null ? 0.0 : value.setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private Map<String, Object> defaultMetadata(Map<String, Object> metadata) {
        Map<String, Object> normalizedMetadata = metadata == null ? new LinkedHashMap<>() : new LinkedHashMap<>(metadata);
        if (!normalizedMetadata.containsKey(Budget.HEALTH_WEIGHT_KEY)
                || normalizedMetadata.get(Budget.HEALTH_WEIGHT_KEY) == null) {
            normalizedMetadata.put(Budget.HEALTH_WEIGHT_KEY, Budget.DEFAULT_HEALTH_WEIGHT);
        }
        return normalizedMetadata;
    }

    private void requireOwnerOrAdmin(Long userId) {
        if (!enforceAuthorization || currentUserProvider == null) {
            return;
        }
        if (!currentUserProvider.isOwnerOrAdmin(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not allowed to access this user's budgets");
        }
    }

    private void requireAdmin() {
        if (!enforceAuthorization || currentUserProvider == null) {
            return;
        }
        if (!currentUserProvider.isAdmin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin role is required for global budget analytics");
        }
    }

    private Long currentUserIdOrNull() {
        if (!enforceAuthorization || currentUserProvider == null) {
            return null;
        }
        return currentUserProvider.getCurrentUserId();
    }

    private String currentUserRoleOrNull() {
        if (!enforceAuthorization || currentUserProvider == null) {
            return null;
        }
        return currentUserProvider.getCurrentUserRole();
    }

    private boolean isWithinUsageRange(BudgetUsageEvent event, Instant startTime, Instant endTime) {
        Instant timestamp = event.getTimestamp();
        if (timestamp == null) {
            return false;
        }
        if (startTime != null && timestamp.isBefore(startTime)) {
            return false;
        }
        return endTime == null || !timestamp.isAfter(endTime);
    }

    private Map<String, Long> groupCountsToMap(List<BudgetGroupCountProjection> projections) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (BudgetGroupCountProjection projection : projections) {
            if (projection.getGroupName() != null) {
                counts.put(projection.getGroupName(), defaultLong(projection.getGroupCount()));
            }
        }
        return counts;
    }

    private Map<String, Object> budgetDetails(Budget budget) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("budgetId", budget.getId());
        details.put("userId", budget.getUserId());
        details.put("category", budget.getCategory() == null ? null : budget.getCategory().name());
        details.put("period", budget.getPeriod() == null ? null : budget.getPeriod().name());
        details.put("status", budget.getStatus() == null ? null : budget.getStatus().name());
        details.put("budgetAmount", budget.getBudgetAmount());
        details.put("spentAmount", budget.getSpentAmount());
        return details;
    }

    private Map<String, Object> analyticsEventDetails(
            LocalDate startDate,
            LocalDate endDate,
            Long userId,
            Long requestedByUserId,
            boolean adminView,
            boolean globalReport
    ) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("startDate", startDate);
        details.put("endDate", endDate);
        if (userId != null) {
            details.put("userId", userId);
        }
        details.put("requestedByUserId", requestedByUserId);
        details.put("adminView", adminView);
        details.put("globalReport", globalReport);
        return details;
    }

    private <T> T cacheGet(String key, Class<T> type) {
        if (redisCacheService == null) {
            return null;
        }
        return redisCacheService.get(key, type);
    }

    private void cachePut(String key, Object value, Duration ttl) {
        if (redisCacheService != null) {
            redisCacheService.put(key, value, ttl);
        }
    }

    private String cacheKey(String prefix, String canonicalParameters) {
        if (redisCacheService == null) {
            return prefix + canonicalParameters;
        }
        return redisCacheService.cacheKey(prefix, canonicalParameters);
    }

    private void invalidateAfterBudgetWrite(Long budgetId) {
        if (redisCacheService != null) {
            redisCacheService.invalidateBudgetDetail(budgetId);
            redisCacheService.invalidateBudgetFeatureCaches();
        }
    }

    private void invalidateAllFeatureCaches() {
        if (redisCacheService != null) {
            redisCacheService.invalidateBudgetFeatureCaches();
        }
    }

    private void notifyBudgetEvent(String action, Object payload) {
        if (budgetEventPublisher != null) {
            budgetEventPublisher.notifyObservers(action, payload);
        }
    }
}