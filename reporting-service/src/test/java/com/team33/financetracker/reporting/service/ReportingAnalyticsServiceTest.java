package com.team33.financetracker.reporting.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team33.financetracker.reporting.audit.ReportAuditService;
import com.team33.financetracker.reporting.cache.RedisCacheService;
import com.team33.financetracker.reporting.dto.FinancialHealthScoreDTO;
import com.team33.financetracker.reporting.exception.BadRequestException;
import com.team33.financetracker.reporting.exception.ResourceNotFoundException;
import com.team33.financetracker.reporting.repository.ReportingAnalyticsRepository;
import com.team33.financetracker.reporting.security.ReportingJwtHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class ReportingAnalyticsServiceTest {

    private ReportingAnalyticsRepository repository;
    private ReportingJwtHelper jwtHelper;
    private RedisCacheService redisCacheService;
    private ReportAuditService auditService;
    private ReportingAnalyticsService service;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        repository = mock(ReportingAnalyticsRepository.class);
        jwtHelper = mock(ReportingJwtHelper.class);
        redisCacheService = mock(RedisCacheService.class);
        auditService = mock(ReportAuditService.class);
        objectMapper = new ObjectMapper();

        service = new ReportingAnalyticsService(repository, jwtHelper, redisCacheService, auditService, objectMapper);
    }

    @Test
    void testA_OfficialSuccessCase_200_Owner() {
        System.out.println("\n--- Test A: Official success case (200 owner) ---");
        Long userId = 1L;
        LocalDate startDate = LocalDate.of(2026, 3, 1);
        LocalDate endDate = LocalDate.of(2026, 3, 31);
        String token = "Bearer OWNER_TOKEN";

        when(jwtHelper.decodeToken(token)).thenReturn(new ReportingJwtHelper.JwtPayload(userId, "USER"));
        when(repository.existsUserById(userId)).thenReturn(true);
        when(redisCacheService.getValue(any())).thenReturn(null);

        // 3 INCOME total 18000
        when(repository.getIncomeTotal(eq(userId), any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(18000.0);
        // 3 EXPENSE total 6000
        when(repository.getExpenseTotal(eq(userId), any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(6000.0);
        // 1 ACTIVE account balance = 15000
        when(repository.getActiveAccountBalance(userId)).thenReturn(15000.0);

        // 2 ACTIVE budgets
        List<Map<String, Object>> budgets = new ArrayList<>();
        Map<String, Object> b1 = new HashMap<>();
        b1.put("budget_amount", 1000.0);
        b1.put("spent_amount", 500.0);
        b1.put("healthweight", 1.5);
        budgets.add(b1);

        Map<String, Object> b2 = new HashMap<>();
        b2.put("budget_amount", 2000.0);
        b2.put("spent_amount", 1000.0);
        b2.put("healthweight", 0.5);
        budgets.add(b2);

        when(repository.getBudgetAdherenceRows(eq(userId), any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(budgets);

        // 1 FinancialGoal
        List<Map<String, Object>> goals = new ArrayList<>();
        Map<String, Object> g1 = new HashMap<>();
        g1.put("target_amount", 10000.0);
        g1.put("current_amount", 5000.0);
        goals.add(g1);

        when(repository.getGoalProgressRows(eq(userId), any(LocalDate.class))).thenReturn(goals);

        FinancialHealthScoreDTO dto = service.getFinancialHealthScore(userId, startDate, endDate, token);
        
        System.out.println("Savings Rate: " + dto.getSavingsRate());
        System.out.println("Budget Adherence: " + dto.getBudgetAdherenceRate());
        System.out.println("Goal Progress: " + dto.getGoalProgressRate());
        System.out.println("Account Liquidity: " + dto.getAccountLiquidityRate());
        System.out.println("Composite Score: " + dto.getCompositeScore());
        System.out.println("Recommendations: " + dto.getRecommendations());

        assertEquals(66.7, dto.getSavingsRate());
        assertEquals(50.0, dto.getBudgetAdherenceRate());
        assertEquals(50.0, dto.getGoalProgressRate());
        // Liquidity: daily = 6000 / 31 = 193.548 -> monthly = 193.548 * 30 = 5806.45
        // 3 * monthly = 17419.35
        // 15000 / 17419.35 = 0.8611 -> 86.1%
        assertEquals(86.1, dto.getAccountLiquidityRate());
        
        // Composite = 0.35 * 66.7 + 0.30 * 50.0 + 0.20 * 50.0 + 0.15 * 86.1
        // = 23.345 + 15.0 + 10.0 + 12.915 = 61.26 -> 61.3
        assertEquals(61.3, dto.getCompositeScore());

        verify(auditService).logEventWithMetadata(any(), eq(userId), eq("ANALYTICS"), eq("ANALYTICS_VIEWED"), any(), any());
        verify(redisCacheService).setValue(anyString(), any(), eq(10L));
        System.out.println("Test A Passed.");
    }

    @Test
    void testB_WrongOwner_403() {
        System.out.println("\n--- Test B: Wrong owner (403) ---");
        Long requestedUserId = 1L;
        String token = "Bearer WRONG_TOKEN";

        when(jwtHelper.decodeToken(token)).thenReturn(new ReportingJwtHelper.JwtPayload(99L, "USER"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> {
            service.getFinancialHealthScore(requestedUserId, LocalDate.now(), LocalDate.now(), token);
        });
        System.out.println("Exception: " + ex.getStatusCode() + " " + ex.getReason());
        assertEquals(403, ex.getStatusCode().value());
        System.out.println("Test B Passed.");
    }

    @Test
    void testC_AdminAccess_200() {
        System.out.println("\n--- Test C: Admin access (200) ---");
        Long requestedUserId = 1L;
        String token = "Bearer ADMIN_TOKEN";

        when(jwtHelper.decodeToken(token)).thenReturn(new ReportingJwtHelper.JwtPayload(99L, "ADMIN"));
        when(repository.existsUserById(requestedUserId)).thenReturn(true);
        when(redisCacheService.getValue(any())).thenReturn(null);

        FinancialHealthScoreDTO dto = service.getFinancialHealthScore(requestedUserId, LocalDate.now(), LocalDate.now(), token);
        assertNotNull(dto);
        System.out.println("Admin successfully retrieved score for User " + requestedUserId);
        System.out.println("Test C Passed.");
    }

    @Test
    void testD_MissingUser_404() {
        System.out.println("\n--- Test D: Missing user (404) ---");
        Long requestedUserId = 999L;
        String token = "Bearer ADMIN_TOKEN";

        when(jwtHelper.decodeToken(token)).thenReturn(new ReportingJwtHelper.JwtPayload(99L, "ADMIN"));
        when(repository.existsUserById(requestedUserId)).thenReturn(false);

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> {
            service.getFinancialHealthScore(requestedUserId, LocalDate.now(), LocalDate.now(), token);
        });
        System.out.println("Exception: 404 " + ex.getMessage());
        System.out.println("Test D Passed.");
    }

    @Test
    void testE_InvalidDate_400() {
        System.out.println("\n--- Test E: Invalid date (400) ---");
        Long userId = 1L;
        String token = "Bearer TOKEN";

        when(jwtHelper.decodeToken(token)).thenReturn(new ReportingJwtHelper.JwtPayload(userId, "USER"));

        LocalDate start = LocalDate.of(2026, 4, 1);
        LocalDate end = LocalDate.of(2026, 3, 1);

        BadRequestException ex = assertThrows(BadRequestException.class, () -> {
            service.getFinancialHealthScore(userId, start, end, token);
        });
        System.out.println("Exception: 400 " + ex.getMessage());
        System.out.println("Test E Passed.");
    }

    @Test
    void testF_UserWithNoTransactions() {
        System.out.println("\n--- Test F: User with no data ---");
        Long userId = 1L;
        String token = "Bearer TOKEN";

        when(jwtHelper.decodeToken(token)).thenReturn(new ReportingJwtHelper.JwtPayload(userId, "USER"));
        when(repository.existsUserById(userId)).thenReturn(true);
        when(redisCacheService.getValue(any())).thenReturn(null);

        when(repository.getIncomeTotal(eq(userId), any(), any())).thenReturn(0.0);
        when(repository.getExpenseTotal(eq(userId), any(), any())).thenReturn(0.0);
        when(repository.getActiveAccountBalance(userId)).thenReturn(0.0);
        when(repository.getBudgetAdherenceRows(eq(userId), any(), any())).thenReturn(Collections.emptyList());
        when(repository.getGoalProgressRows(eq(userId), any())).thenReturn(Collections.emptyList());

        FinancialHealthScoreDTO dto = service.getFinancialHealthScore(userId, LocalDate.now(), LocalDate.now(), token);
        System.out.println("Savings: " + dto.getSavingsRate());
        System.out.println("Budget: " + dto.getBudgetAdherenceRate());
        System.out.println("Goal: " + dto.getGoalProgressRate());
        System.out.println("Liquidity: " + dto.getAccountLiquidityRate());
        System.out.println("Composite: " + dto.getCompositeScore());

        assertEquals(0.0, dto.getSavingsRate());
        assertEquals(0.0, dto.getBudgetAdherenceRate());
        assertEquals(0.0, dto.getGoalProgressRate());
        assertEquals(100.0, dto.getAccountLiquidityRate());
        assertEquals(15.0, dto.getCompositeScore());
        System.out.println("Test F Passed.");
    }

    @Test
    void testG_MissingToken_401() {
        System.out.println("\n--- Test G: Missing token (401) ---");
        when(jwtHelper.decodeToken(null)).thenReturn(null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> {
            service.getFinancialHealthScore(1L, LocalDate.now(), LocalDate.now(), null);
        });
        System.out.println("Exception: " + ex.getStatusCode() + " " + ex.getReason());
        assertEquals(401, ex.getStatusCode().value());
        System.out.println("Test G Passed.");
    }

    @Test
    void testH_RedisCache() {
        System.out.println("\n--- Test H: Redis cache ---");
        Long userId = 1L;
        LocalDate date = LocalDate.now();
        String token = "Bearer TOKEN";
        String cacheKey = "reporting-service::S5-F10::" + userId + "_" + date + "_" + date;

        when(jwtHelper.decodeToken(token)).thenReturn(new ReportingJwtHelper.JwtPayload(userId, "USER"));
        when(repository.existsUserById(userId)).thenReturn(true);

        // First call - cache miss
        when(redisCacheService.getValue(cacheKey)).thenReturn(null);
        service.getFinancialHealthScore(userId, date, date, token);
        verify(redisCacheService, times(1)).setValue(eq(cacheKey), any(), eq(10L));
        System.out.println("Redis key written: " + cacheKey);

        // Second call - cache hit
        FinancialHealthScoreDTO cachedDto = FinancialHealthScoreDTO.builder().compositeScore(99.9).build();
        when(redisCacheService.getValue(cacheKey)).thenReturn(cachedDto);
        FinancialHealthScoreDTO result = service.getFinancialHealthScore(userId, date, date, token);
        assertEquals(99.9, result.getCompositeScore());
        System.out.println("Redis cache hit returned composite: " + result.getCompositeScore());
        
        System.out.println("Test H Passed.");
    }

    @Test
    void testI_MongoLogging() {
        System.out.println("\n--- Test I: Mongo logging on hit and miss ---");
        Long userId = 1L;
        LocalDate date = LocalDate.now();
        String token = "Bearer TOKEN";
        String cacheKey = "reporting-service::S5-F10::" + userId + "_" + date + "_" + date;

        when(jwtHelper.decodeToken(token)).thenReturn(new ReportingJwtHelper.JwtPayload(userId, "USER"));
        when(repository.existsUserById(userId)).thenReturn(true);

        // First call
        when(redisCacheService.getValue(cacheKey)).thenReturn(null);
        service.getFinancialHealthScore(userId, date, date, token);

        // Second call
        FinancialHealthScoreDTO cachedDto = FinancialHealthScoreDTO.builder().compositeScore(50.0).build();
        when(redisCacheService.getValue(cacheKey)).thenReturn(cachedDto);
        service.getFinancialHealthScore(userId, date, date, token);

        verify(auditService, times(2)).logEventWithMetadata(any(), eq(userId), eq("ANALYTICS"), eq("ANALYTICS_VIEWED"), any(), any());
        System.out.println("Mongo ANALYTICS_VIEWED events logged: 2 times");
        System.out.println("Test I Passed.");
    }
}
