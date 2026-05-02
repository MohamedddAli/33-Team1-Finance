package com.team33.financetracker.reporting.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team33.financetracker.reporting.audit.ReportAuditService;
import com.team33.financetracker.reporting.cache.RedisCacheService;
import com.team33.financetracker.reporting.dto.FinancialHealthScoreDTO;
import com.team33.financetracker.reporting.exception.BadRequestException;
import com.team33.financetracker.reporting.exception.ResourceNotFoundException;
import com.team33.financetracker.reporting.repository.ReportingAnalyticsRepository;
import com.team33.financetracker.reporting.security.ReportingJwtHelper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class ReportingAnalyticsService {

    private final ReportingAnalyticsRepository repository;
    private final ReportingJwtHelper jwtHelper;
    private final RedisCacheService redisCacheService;
    private final ReportAuditService auditService;
    private final ObjectMapper objectMapper;

    public ReportingAnalyticsService(ReportingAnalyticsRepository repository,
                                     ReportingJwtHelper jwtHelper,
                                     RedisCacheService redisCacheService,
                                     ReportAuditService auditService,
                                     ObjectMapper objectMapper) {
        this.repository = repository;
        this.jwtHelper = jwtHelper;
        this.redisCacheService = redisCacheService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public FinancialHealthScoreDTO getFinancialHealthScore(Long userId, LocalDate startDate, LocalDate endDate, String authHeader) {
        ReportingJwtHelper.JwtPayload jwtPayload = jwtHelper.decodeToken(authHeader);
        if (jwtPayload == null || jwtPayload.getUid() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing or invalid token");
        }

        boolean isAdmin = "ADMIN".equalsIgnoreCase(jwtPayload.getRole());
        if (!isAdmin && !jwtPayload.getUid().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        if (startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate cannot be after endDate");
        }

        if (!repository.existsUserById(userId)) {
            throw new ResourceNotFoundException("User not found");
        }

        String cacheKey = "reporting-service::S5-F10::" + userId + "_" + startDate + "_" + endDate;
        FinancialHealthScoreDTO result = null;

        Object cached = redisCacheService.getValue(cacheKey);
        if (cached != null) {
            try {
                result = objectMapper.convertValue(cached, FinancialHealthScoreDTO.class);
            } catch (Exception e) {
                // Ignore conversion error and compute
            }
        }

        if (result == null) {
            result = computeScore(userId, startDate, endDate);
            redisCacheService.setValue(cacheKey, result, 10);
        }

        logAuditEvent(userId, jwtPayload.getUid(), jwtPayload.getRole(), startDate, endDate, result.getCompositeScore());

        return result;
    }

    private FinancialHealthScoreDTO computeScore(Long userId, LocalDate startDate, LocalDate endDate) {
        LocalDateTime startDt = startDate.atStartOfDay();
        LocalDateTime endDt = endDate.atTime(LocalTime.MAX);

        double savingsRate = computeSavingsRate(userId, startDt, endDt);
        double budgetAdherenceRate = computeBudgetAdherenceRate(userId, startDt, endDt);
        double goalProgressRate = computeGoalProgressRate(userId);
        double accountLiquidityRate = computeAccountLiquidityRate(userId, startDt, endDt, startDate, endDate);

        double compositeScore = (0.35 * savingsRate) + (0.30 * budgetAdherenceRate) +
                (0.20 * goalProgressRate) + (0.15 * accountLiquidityRate);

        compositeScore = roundToOneDecimal(compositeScore);

        List<String> recommendations = new ArrayList<>();
        if (savingsRate < 50) recommendations.add("Increase savings rate: income:expense ratio is low.");
        if (budgetAdherenceRate < 50) recommendations.add("Revisit budgets: several categories are overspending.");
        if (goalProgressRate < 50) recommendations.add("Set or update financial goals: progress is limited.");
        if (accountLiquidityRate < 50) recommendations.add("Build liquidity: accessible balance is below 3 months of expenses.");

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

    private double computeSavingsRate(Long userId, LocalDateTime start, LocalDateTime end) {
        double income = repository.getIncomeTotal(userId, start, end);
        double expenses = repository.getExpenseTotal(userId, start, end);
        if (income <= 0) return 0.0;
        double rate = 100.0 * (income - expenses) / income;
        return clamp(rate);
    }

    private double computeBudgetAdherenceRate(Long userId, LocalDateTime start, LocalDateTime end) {
        List<Map<String, Object>> rows = repository.getBudgetAdherenceRows(userId, start, end);
        if (rows.isEmpty()) return 0.0;

        double totalWeightedAdherence = 0.0;
        double totalWeight = 0.0;

        for (Map<String, Object> row : rows) {
            double budgetAmount = parseDouble(row.get("budget_amount"));
            if (budgetAmount <= 0) continue;

            double spentAmount = parseDouble(row.get("spent_amount"));
            double weight = parseWeight(row.get("healthweight"));

            if (weight <= 0) continue;

            double adherence = 100.0 * Math.max(0, 1.0 - (spentAmount / budgetAmount));
            totalWeightedAdherence += adherence * weight;
            totalWeight += weight;
        }

        if (totalWeight <= 0) return 0.0;
        return clamp(totalWeightedAdherence / totalWeight);
    }

    private double computeGoalProgressRate(Long userId) {
        List<Map<String, Object>> rows = repository.getGoalProgressRows(userId, LocalDate.now());
        if (rows.isEmpty()) return 0.0;

        double totalRate = 0.0;
        for (Map<String, Object> row : rows) {
            double current = parseDouble(row.get("current_amount"));
            double target = parseDouble(row.get("target_amount"));
            totalRate += 100.0 * Math.min(1.0, current / target);
        }

        return clamp(totalRate / rows.size());
    }

    private double computeAccountLiquidityRate(Long userId, LocalDateTime start, LocalDateTime end, LocalDate startDate, LocalDate endDate) {
        double expenses = repository.getExpenseTotal(userId, start, end);
        if (expenses <= 0) return 100.0;

        long days = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        double monthlyAverage = expenses * 30.0 / days;

        double balance = repository.getActiveAccountBalance(userId);
        if (monthlyAverage <= 0) return 100.0;

        return clamp(100.0 * Math.min(1.0, balance / (3.0 * monthlyAverage)));
    }

    private void logAuditEvent(Long userId, Long requestedBy, String role, LocalDate start, LocalDate end, Double score) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("feature", "S5-F10");
        metadata.put("userId", userId);
        metadata.put("requestedByUserId", requestedBy);
        metadata.put("role", role);
        metadata.put("startDate", start.toString());
        metadata.put("endDate", end.toString());
        metadata.put("compositeScore", score);

        auditService.logEventWithMetadata(null, userId, "ANALYTICS", "ANALYTICS_VIEWED", "Viewed financial health score", metadata);
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(100.0, value));
    }

    private double roundToOneDecimal(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private double parseDouble(Object obj) {
        if (obj == null) return 0.0;
        if (obj instanceof Number) return ((Number) obj).doubleValue();
        try {
            return Double.parseDouble(obj.toString());
        } catch (Exception e) {
            return 0.0;
        }
    }

    private double parseWeight(Object obj) {
        if (obj == null) return 1.0;
        double val = parseDouble(obj);
        return Math.max(0.0, Math.min(2.0, val));
    }
}
