package com.team33.financetracker.reporting.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team33.financetracker.reporting.audit.ReportAuditService;
import com.team33.financetracker.reporting.cache.RedisCacheService;
import com.team33.financetracker.reporting.client.AccountServiceClient;
import com.team33.financetracker.reporting.client.BudgetServiceClient;
import com.team33.financetracker.reporting.client.TransactionServiceClient;
import com.team33.financetracker.reporting.client.UserServiceClient;
import com.team33.financetracker.reporting.dto.FinancialHealthScoreDTO;
import com.team33.financetracker.reporting.exception.BadRequestException;
import com.team33.financetracker.reporting.exception.ResourceNotFoundException;
import com.team33.financetracker.reporting.security.ReportingJwtHelper;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class ReportingAnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(ReportingAnalyticsService.class);

    private final ReportingJwtHelper jwtHelper;
    private final RedisCacheService redisCacheService;
    private final ReportAuditService auditService;
    private final ObjectMapper objectMapper;
    private final UserServiceClient userServiceClient;
    private final AccountServiceClient accountServiceClient;
    private final TransactionServiceClient transactionServiceClient;
    private final BudgetServiceClient budgetServiceClient;

    public ReportingAnalyticsService(ReportingJwtHelper jwtHelper,
                                     RedisCacheService redisCacheService,
                                     ReportAuditService auditService,
                                     ObjectMapper objectMapper,
                                     UserServiceClient userServiceClient,
                                     AccountServiceClient accountServiceClient,
                                     TransactionServiceClient transactionServiceClient,
                                     BudgetServiceClient budgetServiceClient) {
        this.jwtHelper = jwtHelper;
        this.redisCacheService = redisCacheService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        this.userServiceClient = userServiceClient;
        this.accountServiceClient = accountServiceClient;
        this.transactionServiceClient = transactionServiceClient;
        this.budgetServiceClient = budgetServiceClient;
    }

    public FinancialHealthScoreDTO getFinancialHealthScore(Long userId,
                                                           LocalDate startDate,
                                                           LocalDate endDate,
                                                           String authHeader) {
        long startMs = System.currentTimeMillis();
        try (var userScope = com.team33.financetracker.reporting.observability.MdcScope.put("userId", userId)) {
            return getFinancialHealthScoreInternal(userId, startDate, endDate, authHeader, startMs);
        }
    }

    private FinancialHealthScoreDTO getFinancialHealthScoreInternal(Long userId,
                                                                    LocalDate startDate,
                                                                    LocalDate endDate,
                                                                    String authHeader,
                                                                    long startMs) {
        ReportingJwtHelper.JwtPayload jwtPayload = jwtHelper.decodeToken(authHeader);
        if (jwtPayload == null || jwtPayload.getUid() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing or invalid token");
        }

        boolean isAdmin = "ADMIN".equalsIgnoreCase(jwtPayload.getRole());
        if (!isAdmin && !jwtPayload.getUid().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        if (startDate == null || endDate == null) {
            throw new BadRequestException("startDate and endDate are required");
        }

        if (startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate cannot be after endDate");
        }

        ensureUserExists(userId);

        String cacheKey = "reporting-service::S5-F10::" + userId + "_" + startDate + "_" + endDate;
        FinancialHealthScoreDTO result = null;

        Object cached = redisCacheService.getValue(cacheKey);
        if (cached != null) {
            try {
                result = objectMapper.convertValue(cached, FinancialHealthScoreDTO.class);
            } catch (Exception ignored) {
                result = null;
            }
        }

        if (result == null) {
            result = computeScore(userId, startDate, endDate);
            redisCacheService.setValue(cacheKey, result, 10);
        }

        logAuditEvent(userId, jwtPayload.getUid(), jwtPayload.getRole(), startDate, endDate, result.getCompositeScore());

        long elapsedMs = System.currentTimeMillis() - startMs;
        if (elapsedMs > 1000) {
            log.warn("Slow financial-health-score took {}ms", elapsedMs);
        }
        return result;
    }

    private void ensureUserExists(Long userId) {
        try {
            userServiceClient.getUserById(userId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("User not found");
        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "user-service error while validating user: " + e.status()
            );
        }
    }

    private FinancialHealthScoreDTO computeScore(Long userId, LocalDate startDate, LocalDate endDate) {
        List<Map<String, Object>> userTransactions = loadUserTransactions(userId, startDate, endDate);

        double income = totalTransactionsByType(userTransactions, "INCOME");
        double expenses = totalTransactionsByType(userTransactions, "EXPENSE");

        double savingsRate = computeSavingsRate(income, expenses);
        double budgetAdherenceRate = computeBudgetAdherenceRate(userId, startDate, endDate);
        double goalProgressRate = computeGoalProgressRate(userId);
        double accountLiquidityRate = computeAccountLiquidityRate(userId, expenses, startDate, endDate);

        double compositeScore = (0.35 * savingsRate)
                + (0.30 * budgetAdherenceRate)
                + (0.20 * goalProgressRate)
                + (0.15 * accountLiquidityRate);

        compositeScore = roundToOneDecimal(compositeScore);

        List<String> recommendations = new ArrayList<>();
        if (savingsRate < 50) {
            recommendations.add("Increase savings rate: income:expense ratio is low.");
        }
        if (budgetAdherenceRate < 50) {
            recommendations.add("Revisit budgets: several categories are overspending.");
        }
        if (goalProgressRate < 50) {
            recommendations.add("Set or update financial goals: progress is limited.");
        }
        if (accountLiquidityRate < 50) {
            recommendations.add("Build liquidity: accessible balance is below 3 months of expenses.");
        }

        if (recommendations.isEmpty()) {
            recommendations.add("Great job! Your financial health is excellent.");
        }

        return FinancialHealthScoreDTO.builder()
                .userId(userId)
                .compositeScore(compositeScore)
                .savingsRate(roundToOneDecimal(savingsRate))
                .budgetAdherenceRate(roundToOneDecimal(budgetAdherenceRate))
                .goalProgressRate(roundToOneDecimal(goalProgressRate))
                .accountLiquidityRate(roundToOneDecimal(accountLiquidityRate))
                .recommendations(recommendations)
                .build();
    }

    private List<Map<String, Object>> loadUserTransactions(Long userId, LocalDate startDate, LocalDate endDate) {
        List<Map<String, Object>> allTransactions;

        try {
            allTransactions = transactionServiceClient.getAllTransactions();
        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "transaction-service error while loading transactions: " + e.status()
            );
        }

        if (allTransactions == null || allTransactions.isEmpty()) {
            return List.of();
        }

        List<Map<String, Object>> filtered = new ArrayList<>();

        for (Map<String, Object> transaction : allTransactions) {
            Long txUserId = parseLong(transaction.get("userId"));
            if (!Objects.equals(txUserId, userId)) {
                continue;
            }

            String status = parseString(transaction.get("status"));
            if (!"COMPLETED".equalsIgnoreCase(status)) {
                continue;
            }

            LocalDate txDate = parseTransactionDate(transaction.get("transactionDate"));
            if (txDate == null) {
                continue;
            }

            if (txDate.isBefore(startDate) || txDate.isAfter(endDate)) {
                continue;
            }

            filtered.add(transaction);
        }

        return filtered;
    }

    private double totalTransactionsByType(List<Map<String, Object>> transactions, String type) {
        double total = 0.0;

        for (Map<String, Object> transaction : transactions) {
            String txType = parseString(transaction.get("type"));
            if (type.equalsIgnoreCase(txType)) {
                total += parseDouble(transaction.get("amount"));
            }
        }

        return total;
    }

    private double computeSavingsRate(double income, double expenses) {
        if (income <= 0) {
            return 0.0;
        }

        double rate = 100.0 * (income - expenses) / income;
        return clamp(rate);
    }

    private double computeBudgetAdherenceRate(Long userId, LocalDate startDate, LocalDate endDate) {
        Map<String, Object> summary;

        try {
            summary = budgetServiceClient.getBudgetPerformanceSummary(userId, startDate, endDate);
        } catch (FeignException.NotFound e) {
            return 0.0;
        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "budget-service error while loading budget summary: " + e.status()
            );
        }

        if (summary == null || summary.isEmpty()) {
            return 0.0;
        }

        Double directRate = firstDouble(summary,
                "adherenceRate",
                "budgetAdherenceRate",
                "performanceRate",
                "usageRate",
                "healthScore"
        );

        if (directRate != null) {
            return normalizeRate(directRate);
        }

        Double totalBudget = firstDouble(summary,
                "totalBudget",
                "totalBudgetAmount",
                "totalAllocated",
                "budgetAmount",
                "allocatedAmount"
        );

        Double totalSpent = firstDouble(summary,
                "totalSpent",
                "spentAmount",
                "usedAmount",
                "totalUsed",
                "expenses"
        );

        if (totalBudget == null || totalBudget <= 0 || totalSpent == null) {
            return 0.0;
        }

        return clamp(100.0 * Math.max(0.0, 1.0 - (totalSpent / totalBudget)));
    }

    private double computeGoalProgressRate(Long userId) {
        Map<String, Object> profile;

        try {
            profile = userServiceClient.getUserProfile(userId);
        } catch (FeignException.NotFound e) {
            return 0.0;
        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "user-service error while loading user profile: " + e.status()
            );
        }

        Object goalsObject = profile.get("financialGoals");
        if (goalsObject == null) {
            goalsObject = profile.get("goals");
        }

        if (!(goalsObject instanceof List<?> goals) || goals.isEmpty()) {
            return 0.0;
        }

        double totalProgress = 0.0;
        int countedGoals = 0;

        for (Object goalObject : goals) {
            if (!(goalObject instanceof Map<?, ?> rawGoal)) {
                continue;
            }

            Map<String, Object> goal = toStringObjectMap(rawGoal);
            double current = parseDouble(firstValue(goal, "currentAmount", "current_amount"));
            double target = parseDouble(firstValue(goal, "targetAmount", "target_amount"));

            if (target <= 0) {
                continue;
            }

            totalProgress += 100.0 * Math.min(1.0, current / target);
            countedGoals++;
        }

        if (countedGoals == 0) {
            return 0.0;
        }

        return clamp(totalProgress / countedGoals);
    }

    private double computeAccountLiquidityRate(Long userId,
                                               double expenses,
                                               LocalDate startDate,
                                               LocalDate endDate) {
        if (expenses <= 0) {
            return 100.0;
        }

        Map<String, Object> summary;

        try {
            summary = accountServiceClient.getBalanceSummary(userId);
        } catch (FeignException.NotFound e) {
            return 0.0;
        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "account-service error while loading balance summary: " + e.status()
            );
        }

        double balance = 0.0;

        Double directBalance = firstDouble(summary,
                "totalBalance",
                "total",
                "balance",
                "activeBalance",
                "totalActiveBalance"
        );

        if (directBalance != null) {
            balance = directBalance;
        } else {
            Object breakdown = firstValue(summary, "breakdown", "currencyBreakdown", "balanceBreakdown");
            if (breakdown instanceof Map<?, ?> map) {
                for (Object value : map.values()) {
                    balance += parseDouble(value);
                }
            }
        }

        long days = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        if (days <= 0) {
            return 0.0;
        }

        double monthlyAverageExpenses = expenses * 30.0 / days;
        if (monthlyAverageExpenses <= 0) {
            return 100.0;
        }

        return clamp(100.0 * Math.min(1.0, balance / (3.0 * monthlyAverageExpenses)));
    }

    private void logAuditEvent(Long userId,
                               Long requestedBy,
                               String role,
                               LocalDate start,
                               LocalDate end,
                               Double score) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("feature", "S5-F10");
        metadata.put("userId", userId);
        metadata.put("requestedByUserId", requestedBy);
        metadata.put("role", role);
        metadata.put("startDate", start.toString());
        metadata.put("endDate", end.toString());
        metadata.put("compositeScore", score);

        auditService.logEventWithMetadata(
                null,
                userId,
                "ANALYTICS",
                "ANALYTICS_VIEWED",
                "Viewed financial health score",
                metadata
        );
    }

    private Object firstValue(Map<String, Object> map, String... keys) {
        if (map == null) {
            return null;
        }

        for (String key : keys) {
            if (map.containsKey(key)) {
                return map.get(key);
            }
        }

        return null;
    }

    private Double firstDouble(Map<String, Object> map, String... keys) {
        Object value = firstValue(map, keys);
        if (value == null) {
            return null;
        }

        return parseDouble(value);
    }

    private Map<String, Object> toStringObjectMap(Map<?, ?> rawMap) {
        Map<String, Object> converted = new HashMap<>();

        for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
            if (entry.getKey() != null) {
                converted.put(entry.getKey().toString(), entry.getValue());
            }
        }

        return converted;
    }

    private LocalDate parseTransactionDate(Object value) {
        if (value == null) {
            return null;
        }

        String text = value.toString();

        try {
            return LocalDateTime.parse(text).toLocalDate();
        } catch (Exception ignored) {
        }

        try {
            return OffsetDateTime.parse(text).toLocalDate();
        } catch (Exception ignored) {
        }

        try {
            return Instant.parse(text).atZone(ZoneOffset.UTC).toLocalDate();
        } catch (Exception ignored) {
        }

        try {
            return LocalDate.parse(text);
        } catch (Exception ignored) {
            return null;
        }
    }

    private String parseString(Object obj) {
        return obj == null ? "" : obj.toString();
    }

    private Long parseLong(Object obj) {
        if (obj == null) {
            return null;
        }

        if (obj instanceof Number number) {
            return number.longValue();
        }

        try {
            return Long.parseLong(obj.toString());
        } catch (Exception e) {
            return null;
        }
    }

    private double parseDouble(Object obj) {
        if (obj == null) {
            return 0.0;
        }

        if (obj instanceof Number number) {
            return number.doubleValue();
        }

        try {
            return Double.parseDouble(obj.toString());
        } catch (Exception e) {
            return 0.0;
        }
    }

    private double normalizeRate(double value) {
        if (value <= 1.0) {
            return clamp(value * 100.0);
        }

        return clamp(value);
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(100.0, value));
    }

    private double roundToOneDecimal(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }
}