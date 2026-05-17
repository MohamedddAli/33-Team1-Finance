package com.team33.financetracker.budget.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.team33.financetracker.budget.client.UserServiceClient;
import com.team33.financetracker.budget.dto.BatchBudgetCreateRequest;
import com.team33.financetracker.budget.dto.BatchBudgetCreateResponse;
import com.team33.financetracker.budget.dto.BatchBudgetItemRequest;
import com.team33.financetracker.budget.dto.BudgetPerformanceDTO;
import com.team33.financetracker.budget.dto.BudgetSummaryDTO;
import com.team33.financetracker.budget.dto.NearLimitBudgetDto;
import com.team33.financetracker.budget.dto.OverspentBudgetDTO;
import com.team33.financetracker.budget.dto.PurgeBudgetResponseDto;
import com.team33.financetracker.budget.dto.UserDTO;
import com.team33.financetracker.budget.exception.BadRequestException;
import com.team33.financetracker.budget.exception.ResourceNotFoundException;
import com.team33.financetracker.budget.model.Budget;
import com.team33.financetracker.budget.model.BudgetCategory;
import com.team33.financetracker.budget.model.BudgetPeriod;
import com.team33.financetracker.budget.model.BudgetStatus;
import com.team33.financetracker.budget.repository.BudgetAlertProjection;
import com.team33.financetracker.budget.repository.BudgetAnalyticsRepository;
import com.team33.financetracker.budget.repository.BudgetPerformanceProjection;
import com.team33.financetracker.budget.repository.BudgetRepository;
import com.team33.financetracker.budget.repository.OverspentBudgetProjection;
import com.team33.financetracker.budget.repository.UserLookupRepository;
import com.team33.financetracker.budget.repository.UserQueryRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BudgetServiceImplTest {

    @Mock
    private BudgetRepository budgetRepository;

    @Mock
    private UserQueryRepository userQueryRepository;

    @Mock
    private BudgetAnalyticsRepository budgetAnalyticsRepository;

    @Mock
    private UserLookupRepository userLookupRepository;

    @Mock
    private UserServiceClient userServiceClient;

    private BudgetServiceImpl budgetService;

    @BeforeEach
    void setUp() {
        budgetService = new BudgetServiceImpl(
                budgetRepository,
                userQueryRepository,
                budgetAnalyticsRepository,
                userLookupRepository,
                null,
                null,
                null,
                null,
                null,
                userServiceClient
        );
    }

    @Test
    void getActiveBudgetReturnsMostRecentActiveBudgetForUserAndCategory() {
        Long userId = 10L;
        Budget mostRecentBudget = budget(101L, userId, BudgetCategory.FOOD, BudgetStatus.ACTIVE);

        when(budgetRepository.findMostRecentActiveBudget(userId, "FOOD")).thenReturn(Optional.of(mostRecentBudget));

        Budget result = budgetService.getActiveBudget(userId, " food ");

        assertSame(mostRecentBudget, result);
        verify(budgetRepository).findMostRecentActiveBudget(userId, "FOOD");
    }

    @Test
    void getActiveBudgetThrowsWhenUserHasNoActiveBudgetForCategory() {
        Long userId = 10L;

        when(budgetRepository.findMostRecentActiveBudget(userId, "FOOD")).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> budgetService.getActiveBudget(userId, "FOOD")
        );

        assertEquals("No active budget found for user 10 in category FOOD", exception.getMessage());
    }

    @Test
    void updateBudgetMetadataMergesIncomingFieldsIntoExistingMetadata() {
        Budget budget = budget(201L, 20L, BudgetCategory.FOOD, BudgetStatus.ACTIVE);
        Map<String, Object> existingMetadata = new LinkedHashMap<>();
        existingMetadata.put("currency", "USD");
        existingMetadata.put("alertThreshold", 0.6);
        budget.setMetadata(existingMetadata);

        Map<String, Object> incomingMetadata = new LinkedHashMap<>();
        incomingMetadata.put("alertThreshold", 0.8);
        incomingMetadata.put("rolloverEnabled", true);

        when(budgetRepository.findById(201L)).thenReturn(Optional.of(budget));
        when(budgetRepository.save(budget)).thenReturn(budget);

        Budget result = budgetService.updateBudgetMetadata(201L, incomingMetadata);

        assertNotNull(result.getMetadata());
        assertEquals("USD", result.getMetadata().get("currency"));
        assertEquals(0.8, result.getMetadata().get("alertThreshold"));
        assertEquals(true, result.getMetadata().get("rolloverEnabled"));
        verify(budgetRepository).save(budget);
    }

    @Test
    void updateBudgetMetadataThrowsWhenBudgetDoesNotExist() {
        when(budgetRepository.findById(404L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> budgetService.updateBudgetMetadata(404L, Map.of("alertThreshold", 0.8))
        );

        assertEquals("Budget with id 404 was not found", exception.getMessage());
        verify(budgetRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void findNearLimitBudgetsReturnsBudgetsMeetingThresholdAndStatusInSortedOrder() {
        List<NearLimitBudgetDto> expected = List.of(
                new NearLimitBudgetDto(
                        1L,
                        "Mona",
                        "FOOD",
                        new BigDecimal("1000"),
                        new BigDecimal("900"),
                        new BigDecimal("90.00"),
                        new BigDecimal("100")
                ),
                new NearLimitBudgetDto(
                        3L,
                        "Mona",
                        "FOOD",
                        new BigDecimal("1000"),
                        new BigDecimal("750"),
                        new BigDecimal("75.00"),
                        new BigDecimal("250")
                )
        );

        when(budgetRepository.findNearLimitBudgetAlerts(new BigDecimal("0.7"), "ACTIVE")).thenReturn(List.of(
                new TestBudgetAlertProjection(1L, 7L, "FOOD", new BigDecimal("1000"), new BigDecimal("900"), new BigDecimal("90.00"), new BigDecimal("100")),
                new TestBudgetAlertProjection(3L, 7L, "FOOD", new BigDecimal("1000"), new BigDecimal("750"), new BigDecimal("75.00"), new BigDecimal("250"))
        ));
        when(userServiceClient.getUsersByIds(List.of(7L))).thenReturn(List.of(new UserDTO(7L, "Mona", "mona", null)));

        List<NearLimitBudgetDto> result = budgetService.findNearLimitBudgets(new BigDecimal("0.7"), "active");

        assertEquals(expected, result);
        verify(budgetRepository).findNearLimitBudgetAlerts(new BigDecimal("0.7"), "ACTIVE");
    }

    @Test
    void findNearLimitBudgetsReturnsOnlyHighestUsageBudgetsForHigherThreshold() {
        List<NearLimitBudgetDto> expected = List.of(
                new NearLimitBudgetDto(
                        1L,
                        "Mona",
                        "FOOD",
                        new BigDecimal("1000"),
                        new BigDecimal("900"),
                        new BigDecimal("90.00"),
                        new BigDecimal("100")
                )
        );

        when(budgetRepository.findNearLimitBudgetAlerts(new BigDecimal("0.95"), "ACTIVE")).thenReturn(List.of(
                new TestBudgetAlertProjection(1L, 7L, "FOOD", new BigDecimal("1000"), new BigDecimal("900"), new BigDecimal("90.00"), new BigDecimal("100"))
        ));
        when(userServiceClient.getUsersByIds(List.of(7L))).thenReturn(List.of(new UserDTO(7L, "Mona", "mona", null)));

        List<NearLimitBudgetDto> result = budgetService.findNearLimitBudgets(new BigDecimal("0.95"), "ACTIVE");

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).budgetId());
    }

    @Test
    void createBudgetsBatchSavesAllBudgetsWithActiveStatus() {
        Long userId = 55L;
        BatchBudgetCreateRequest request = new BatchBudgetCreateRequest(
                userId,
                List.of(
                        batchItem("FOOD", "500", "MONTHLY", LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 30)),
                        batchItem("TRANSPORT", "300", "MONTHLY", LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 30)),
                        batchItem("RENT", "1200", "MONTHLY", LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 30))
                )
        );

        when(userServiceClient.getUser(userId)).thenReturn(new UserDTO(userId, "Mona", "mona", null));
        when(budgetRepository.saveAll(org.mockito.ArgumentMatchers.anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        BatchBudgetCreateResponse response = budgetService.createBudgetsBatch(request);

        assertEquals(3, response.createdCount());

        ArgumentCaptor<List<Budget>> budgetsCaptor = ArgumentCaptor.forClass(List.class);
        verify(budgetRepository).saveAll(budgetsCaptor.capture());
        List<Budget> savedBudgets = budgetsCaptor.getValue();
        assertEquals(3, savedBudgets.size());
        assertEquals(BudgetStatus.ACTIVE, savedBudgets.get(0).getStatus());
        assertEquals(BudgetStatus.ACTIVE, savedBudgets.get(1).getStatus());
        assertEquals(BudgetStatus.ACTIVE, savedBudgets.get(2).getStatus());
        assertEquals(BudgetCategory.FOOD, savedBudgets.get(0).getCategory());
        assertEquals(BudgetCategory.TRANSPORT, savedBudgets.get(1).getCategory());
        assertEquals(BudgetCategory.RENT, savedBudgets.get(2).getCategory());
    }

    @Test
    void createBudgetsBatchThrowsBadRequestWhenDatesAreInvalid() {
        BatchBudgetCreateRequest request = new BatchBudgetCreateRequest(
                55L,
                List.of(batchItem("FOOD", "500", "MONTHLY", LocalDate.of(2026, 4, 30), LocalDate.of(2026, 4, 1)))
        );

        when(userServiceClient.getUser(55L)).thenReturn(new UserDTO(55L, "Mona", "mona", null));

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> budgetService.createBudgetsBatch(request)
        );

        assertEquals("startDate must be before endDate", exception.getMessage());
        verify(budgetRepository, never()).saveAll(org.mockito.ArgumentMatchers.anyList());
    }

    @Test
    void createBudgetsBatchThrowsWhenUserDoesNotExist() {
        BatchBudgetCreateRequest request = new BatchBudgetCreateRequest(
                404L,
                List.of(batchItem("FOOD", "500", "MONTHLY", LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 30)))
        );

        when(userServiceClient.getUser(404L)).thenThrow(new ResourceNotFoundException("User not found with id 404"));

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> budgetService.createBudgetsBatch(request));

        assertEquals("User not found with id 404", exception.getMessage());
        verify(budgetRepository, never()).saveAll(org.mockito.ArgumentMatchers.anyList());
    }

    @Test
    void findBudgetsByMetadataReturnsGreaterThanMatches() {
        List<Budget> expected = List.of(
                budget(301L, 1L, BudgetCategory.FOOD, BudgetStatus.ACTIVE),
                budget(302L, 1L, BudgetCategory.FOOD, BudgetStatus.ACTIVE)
        );

        when(budgetAnalyticsRepository.findBudgetsByMetadata("alertThreshold", "gt", "0.6")).thenReturn(expected);

        List<Budget> result = budgetService.findBudgetsByMetadata("alertThreshold", "gt", "0.6");

        assertEquals(2, result.size());
        assertSame(expected, result);
    }

    @Test
    void findBudgetsByMetadataReturnsEqualMatches() {
        List<Budget> expected = List.of(budget(303L, 1L, BudgetCategory.FOOD, BudgetStatus.ACTIVE));

        when(budgetAnalyticsRepository.findBudgetsByMetadata("alertThreshold", "eq", "0.5")).thenReturn(expected);

        List<Budget> result = budgetService.findBudgetsByMetadata("alertThreshold", "eq", "0.5");

        assertEquals(1, result.size());
        assertEquals(303L, result.get(0).getId());
    }

    @Test
    void findBudgetsByMetadataThrowsBadRequestForInvalidOperator() {
        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> budgetService.findBudgetsByMetadata("alertThreshold", "xyz", "0.5")
        );

        assertEquals("operator must be one of: eq, gt, lt", exception.getMessage());
        verify(budgetAnalyticsRepository, never()).findBudgetsByMetadata("alertThreshold", "xyz", "0.5");
    }

    @Test
    void findBudgetHistoryReturnsBudgetsInDateRangeOrderedAscending() {
        List<Budget> expected = List.of(
                budget(401L, 1L, BudgetCategory.FOOD, BudgetStatus.ACTIVE),
                budget(402L, 2L, BudgetCategory.TRANSPORT, BudgetStatus.ACTIVE),
                budget(403L, 3L, BudgetCategory.FOOD, BudgetStatus.ACTIVE)
        );

        when(budgetRepository.findBudgetHistory(
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 31),
                null
        )).thenReturn(expected);

        List<Budget> result = budgetService.findBudgetHistory(
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 31),
                null
        );

        assertEquals(3, result.size());
        assertSame(expected, result);
    }

    @Test
    void findBudgetHistoryReturnsCategoryFilteredBudgets() {
        List<Budget> expected = List.of(
                budget(404L, 1L, BudgetCategory.FOOD, BudgetStatus.ACTIVE),
                budget(405L, 2L, BudgetCategory.FOOD, BudgetStatus.ACTIVE)
        );

        when(budgetRepository.findBudgetHistory(
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 31),
                "FOOD"
        )).thenReturn(expected);

        List<Budget> result = budgetService.findBudgetHistory(
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 31),
                "food"
        );

        assertEquals(2, result.size());
        verify(budgetRepository).findBudgetHistory(
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 31),
                "FOOD"
        );
    }

    @Test
    void findBudgetHistoryReturnsEmptyListWhenNoBudgetsExistInRange() {
        when(budgetRepository.findBudgetHistory(
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 31),
                null
        )).thenReturn(List.of());

        List<Budget> result = budgetService.findBudgetHistory(
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 31),
                null
        );

        assertEquals(0, result.size());
    }

    @Test
    void purgeOldBudgetsReturnsDeletedCountAndDeletesOnlyOldCompletedOrExceededBudgets() {
        when(budgetRepository.countPurgeableBudgets(org.mockito.ArgumentMatchers.any(LocalDateTime.class))).thenReturn(7L);
        when(budgetRepository.purgeOldBudgets(org.mockito.ArgumentMatchers.any(LocalDateTime.class))).thenReturn(7);

        PurgeBudgetResponseDto response = budgetService.purgeOldBudgets(30);

        assertEquals(7L, response.deletedCount());

        ArgumentCaptor<LocalDateTime> cutoffCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(budgetRepository).countPurgeableBudgets(cutoffCaptor.capture());
        LocalDateTime cutoff = cutoffCaptor.getValue();
        verify(budgetRepository).purgeOldBudgets(cutoff);
    }

    @Test
    void purgeOldBudgetsDoesNotDeleteWhenNothingMatchesCutoff() {
        when(budgetRepository.countPurgeableBudgets(org.mockito.ArgumentMatchers.any(LocalDateTime.class))).thenReturn(0L);

        PurgeBudgetResponseDto response = budgetService.purgeOldBudgets(30);

        assertEquals(0L, response.deletedCount());
        verify(budgetRepository, never()).purgeOldBudgets(org.mockito.ArgumentMatchers.any(LocalDateTime.class));
    }

    @Test
    void getBudgetPerformanceSummaryReturnsAggregatedDto() {
        Long userId = 88L;
        when(budgetRepository.getBudgetPerformanceSummary(
                userId,
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 31)
        )).thenReturn(new TestBudgetPerformanceProjection(
                5L,
                new BigDecimal("5000"),
                new BigDecimal("4300"),
                new BigDecimal("86.0"),
                2L
        ));

        BudgetPerformanceDTO result = budgetService.getBudgetPerformanceSummary(
                userId,
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 31)
        );

        assertEquals(userId, result.userId());
        assertEquals(5L, result.totalBudgets());
        assertEquals(new BigDecimal("5000"), result.totalBudgeted());
        assertEquals(new BigDecimal("4300"), result.totalSpent());
        assertEquals(86.0, result.averageUtilization());
        assertEquals(2L, result.exceededCount());
    }

    @Test
    void findOverspentBudgetsReturnsOnlyWarningNotSentBudgetsAboveThreshold() {
        when(budgetRepository.findOverspentBudgets(new BigDecimal("10"), true)).thenReturn(List.of(
                new TestOverspentBudgetProjection(
                        501L,
                        1L,
                        "Amina",
                        "FOOD",
                        new BigDecimal("1000"),
                        new BigDecimal("1200"),
                        new BigDecimal("20.00"),
                        false
                )
        ));
        when(userServiceClient.getUsersByIds(List.of(1L))).thenReturn(List.of(new UserDTO(1L, "Amina", "amina", null)));

        List<OverspentBudgetDTO> result = budgetService.findOverspentBudgets(new BigDecimal("10"), true);

        assertEquals(1, result.size());
        assertEquals(501L, result.get(0).budgetId());
        assertEquals("Amina", result.get(0).userName());
        assertEquals(20.0, result.get(0).overspendPercentage());
        assertEquals(false, result.get(0).warningSent());
    }

    @Test
    void findOverspentBudgetsReturnsAllOverspentBudgetsWhenWarningFilterDisabled() {
        when(budgetRepository.findOverspentBudgets(new BigDecimal("0"), false)).thenReturn(List.of(
                new TestOverspentBudgetProjection(
                        501L,
                        1L,
                        "Amina",
                        "FOOD",
                        new BigDecimal("1000"),
                        new BigDecimal("1200"),
                        new BigDecimal("20.00"),
                        false
                ),
                new TestOverspentBudgetProjection(
                        502L,
                        2L,
                        "Youssef",
                        "RENT",
                        new BigDecimal("1000"),
                        new BigDecimal("1050"),
                        new BigDecimal("5.00"),
                        true
                )
        ));
        when(userServiceClient.getUsersByIds(List.of(1L, 2L))).thenReturn(List.of(
                new UserDTO(1L, "Amina", "amina", null),
                new UserDTO(2L, "Youssef", "youssef", null)
        ));

        List<OverspentBudgetDTO> result = budgetService.findOverspentBudgets(new BigDecimal("0"), false);

        assertEquals(2, result.size());
        assertEquals(501L, result.get(0).budgetId());
        assertEquals(502L, result.get(1).budgetId());
    }

    @Test
    void getBudgetSummaryReturnsWeightedTotalsSafely() {
        Budget first = budget(601L, 44L, BudgetCategory.FOOD, BudgetStatus.ACTIVE);
        first.setBudgetAmount(1000.0);
        first.setSpentAmount(500.0);
        first.setMetadata(new LinkedHashMap<>(Map.of("healthWeight", 2.0)));
        Budget second = budget(602L, 44L, BudgetCategory.RENT, BudgetStatus.EXCEEDED);
        second.setBudgetAmount(1000.0);
        second.setSpentAmount(1500.0);
        second.setMetadata(new LinkedHashMap<>(Map.of("healthWeight", 1.0)));
        when(budgetRepository.findBudgetsForSummary(44L, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31)))
                .thenReturn(List.of(first, second));

        BudgetSummaryDTO result = budgetService.getBudgetSummary(44L, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31));

        assertEquals(2000.0, result.totalBudgeted());
        assertEquals(2000.0, result.totalSpent());
        assertEquals(83.33333333333333, result.weightedAdherenceRate());
    }

    @Test
    void countActiveBudgetsForUserReturnsIntegerCount() {
        when(budgetRepository.countByUserIdAndStatus(55L, BudgetStatus.ACTIVE)).thenReturn(3L);

        int result = budgetService.countActiveBudgetsForUser(55L);

        assertEquals(3, result);
    }

    private Budget budget(Long id, Long userId, BudgetCategory category, BudgetStatus status) {
        Budget budget = new Budget();
        budget.setId(id);
        budget.setUserId(userId);
        budget.setCategory(category);
        budget.setBudgetAmount(1000.0);
        budget.setSpentAmount(500.0);
        budget.setPeriod(BudgetPeriod.MONTHLY);
        budget.setStartDate(LocalDate.of(2026, 4, 1));
        budget.setEndDate(LocalDate.of(2026, 4, 30));
        budget.setStatus(status);
        budget.setMetadata(new LinkedHashMap<>());
        return budget;
    }

    private BatchBudgetItemRequest batchItem(
            String category,
            String amount,
            String period,
            LocalDate startDate,
            LocalDate endDate
    ) {
        return new BatchBudgetItemRequest(
                category,
                new BigDecimal(amount),
                period,
                startDate,
                endDate,
                Map.of("alertThreshold", new BigDecimal("0.8"))
        );
    }

    private static final class TestBudgetAlertProjection implements BudgetAlertProjection {
        private final Long budgetId;
        private final Long userId;
        private final String category;
        private final BigDecimal budgetAmount;
        private final BigDecimal spentAmount;
        private final BigDecimal percentUsed;
        private final BigDecimal remainingAmount;

        private TestBudgetAlertProjection(
                Long budgetId,
                Long userId,
                String category,
                BigDecimal budgetAmount,
                BigDecimal spentAmount,
                BigDecimal percentUsed,
                BigDecimal remainingAmount
        ) {
            this.budgetId = budgetId;
            this.userId = userId;
            this.category = category;
            this.budgetAmount = budgetAmount;
            this.spentAmount = spentAmount;
            this.percentUsed = percentUsed;
            this.remainingAmount = remainingAmount;
        }

        @Override
        public Long getBudgetId() {
            return budgetId;
        }

        @Override
        public Long getUserId() {
            return userId;
        }

        @Override
        public String getCategory() {
            return category;
        }

        @Override
        public BigDecimal getBudgetAmount() {
            return budgetAmount;
        }

        @Override
        public BigDecimal getSpentAmount() {
            return spentAmount;
        }

        @Override
        public BigDecimal getPercentUsed() {
            return percentUsed;
        }

        @Override
        public BigDecimal getRemainingAmount() {
            return remainingAmount;
        }
    }

    private static final class TestBudgetPerformanceProjection implements BudgetPerformanceProjection {
        private final Long totalBudgets;
        private final BigDecimal totalBudgeted;
        private final BigDecimal totalSpent;
        private final BigDecimal averageUtilization;
        private final Long exceededCount;

        private TestBudgetPerformanceProjection(
                Long totalBudgets,
                BigDecimal totalBudgeted,
                BigDecimal totalSpent,
                BigDecimal averageUtilization,
                Long exceededCount
        ) {
            this.totalBudgets = totalBudgets;
            this.totalBudgeted = totalBudgeted;
            this.totalSpent = totalSpent;
            this.averageUtilization = averageUtilization;
            this.exceededCount = exceededCount;
        }

        @Override
        public Long getTotalBudgets() {
            return totalBudgets;
        }

        @Override
        public BigDecimal getTotalBudgeted() {
            return totalBudgeted;
        }

        @Override
        public BigDecimal getTotalSpent() {
            return totalSpent;
        }

        @Override
        public BigDecimal getAverageUtilization() {
            return averageUtilization;
        }

        @Override
        public Long getExceededCount() {
            return exceededCount;
        }
    }

    private static final class TestOverspentBudgetProjection implements OverspentBudgetProjection {
        private final Long budgetId;
        private final Long userId;
        private final String userName;
        private final String category;
        private final BigDecimal budgetAmount;
        private final BigDecimal spentAmount;
        private final BigDecimal overspendPercentage;
        private final Boolean warningSent;

        private TestOverspentBudgetProjection(
                Long budgetId,
                Long userId,
                String userName,
                String category,
                BigDecimal budgetAmount,
                BigDecimal spentAmount,
                BigDecimal overspendPercentage,
                Boolean warningSent
        ) {
            this.budgetId = budgetId;
            this.userId = userId;
            this.userName = userName;
            this.category = category;
            this.budgetAmount = budgetAmount;
            this.spentAmount = spentAmount;
            this.overspendPercentage = overspendPercentage;
            this.warningSent = warningSent;
        }

        @Override
        public Long getBudgetId() {
            return budgetId;
        }

        @Override
        public Long getUserId() {
            return userId;
        }

        @Override
        public String getUserName() {
            return userName;
        }

        @Override
        public String getCategory() {
            return category;
        }

        @Override
        public BigDecimal getBudgetAmount() {
            return budgetAmount;
        }

        @Override
        public BigDecimal getSpentAmount() {
            return spentAmount;
        }

        @Override
        public BigDecimal getOverspendPercentage() {
            return overspendPercentage;
        }

        @Override
        public Boolean getWarningSent() {
            return warningSent;
        }
    }
}
