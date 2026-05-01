package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.cache.RedisCacheService;
import com.team33.financetracker.reporting.dto.FinancialHealthScoreDTO;
import com.team33.financetracker.reporting.exception.BadRequestException;
import com.team33.financetracker.reporting.exception.ResourceNotFoundException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class FinancialHealthScoreServiceImpl implements FinancialHealthScoreService {

    private final JdbcTemplate jdbcTemplate;
    private final RedisCacheService redisCacheService;
    private final ObservableSubject observableSubject;

    public FinancialHealthScoreServiceImpl(
            JdbcTemplate jdbcTemplate,
            RedisCacheService redisCacheService,
            MongoEventLogger mongoEventLogger) {

        this.jdbcTemplate      = jdbcTemplate;
        this.redisCacheService = redisCacheService;

        // Wire Observer chain
        this.observableSubject = new ObservableSubject();
        this.observableSubject.register(mongoEventLogger);
    }

    @Override
    public FinancialHealthScoreDTO getFinancialHealthScore(
            Long userId, LocalDate startDate, LocalDate endDate) {

        // ── 1. Validate date range ────────────────────────────────────────────
        if (startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate must not be after endDate");
        }

        // ── 2. Log ANALYTICS_VIEWED on EVERY call (before cache check) ────────
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("userId",    userId);
        payload.put("startDate", startDate.toString());
        payload.put("endDate",   endDate.toString());
        payload.put("action",    "ANALYTICS_VIEWED");
        observableSubject.notifyObservers("ANALYTICS_VIEWED", payload);

        // ── 3. Check Redis cache ──────────────────────────────────────────────
        String cacheKey = "reporting-service::S5-F10::" + userId
                + "::" + startDate + "::" + endDate;
        Object cached = redisCacheService.getValue(cacheKey);
        if (cached != null) {
            return (FinancialHealthScoreDTO) cached;
        }

        // ── 4. Verify user exists ─────────────────────────────────────────────
        Integer userCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE id = ?",
                Integer.class, userId);
        if (userCount == null || userCount == 0) {
            throw new ResourceNotFoundException("User not found: " + userId);
        }

        // ── 5. Expand date range to full-day boundaries ───────────────────────
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end   = endDate.atTime(23, 59, 59, 999_000_000);

        // ── 6. Compute four component rates ──────────────────────────────────
        double savingsRate        = computeSavingsRate(userId, start, end);
        double budgetAdherenceRate = computeBudgetAdherenceRate(userId, start, end);
        double goalProgressRate   = computeGoalProgressRate(userId);
        double accountLiquidityRate = computeAccountLiquidityRate(
                userId, start, end, startDate, endDate);

        // ── 7. Composite score ────────────────────────────────────────────────
        double composite = 0.35 * savingsRate
                + 0.30 * budgetAdherenceRate
                + 0.20 * goalProgressRate
                + 0.15 * accountLiquidityRate;

        // Round to 1 decimal
        double compositeScore = Math.round(composite * 10.0) / 10.0;

        // ── 8. Recommendations ────────────────────────────────────────────────
        List<String> recommendations = buildRecommendations(
                savingsRate, budgetAdherenceRate,
                goalProgressRate, accountLiquidityRate);

        // ── 9. Build DTO via Builder ──────────────────────────────────────────
        FinancialHealthScoreDTO dto = FinancialHealthScoreDTO.builder()
                .userId(userId)
                .compositeScore(compositeScore)
                .savingsRate(Math.round(savingsRate * 10.0) / 10.0)
                .budgetAdherenceRate(Math.round(budgetAdherenceRate * 10.0) / 10.0)
                .goalProgressRate(Math.round(goalProgressRate * 10.0) / 10.0)
                .accountLiquidityRate(Math.round(accountLiquidityRate * 10.0) / 10.0)
                .recommendations(recommendations)
                .build();

        // ── 10. Cache for 10 minutes ──────────────────────────────────────────
        redisCacheService.setValue(cacheKey, dto, 10);

        return dto;
    }

    // ── savingsRate ───────────────────────────────────────────────────────────

    private double computeSavingsRate(Long userId,
                                      LocalDateTime start, LocalDateTime end) {
        // Join transactions → accounts to scope by userId
        String sql = """
                SELECT
                    COALESCE(SUM(CASE WHEN t.type = 'INCOME'  THEN t.amount ELSE 0 END), 0) AS totalIncome,
                    COALESCE(SUM(CASE WHEN t.type = 'EXPENSE' THEN t.amount ELSE 0 END), 0) AS totalExpenses
                FROM transactions t
                JOIN accounts a ON t.account_id = a.id
                WHERE a.user_id = ?
                  AND t.status = 'COMPLETED'
                  AND t.transaction_date >= ?
                  AND t.transaction_date <= ?
                """;

        Map<String, Object> row = jdbcTemplate.queryForMap(sql, userId, start, end);
        double income   = toDouble(row.get("totalIncome"));
        double expenses = toDouble(row.get("totalExpenses"));

        if (income == 0) return 0.0;
        return clamp(100.0 * (income - expenses) / income);
    }

    // ── budgetAdherenceRate ───────────────────────────────────────────────────

    private double computeBudgetAdherenceRate(Long userId,
                                              LocalDateTime start, LocalDateTime end) {
        String sql = """
                SELECT budget_amount, spent_amount, metadata
                FROM budgets
                WHERE user_id = ?
                  AND created_at >= ?
                  AND created_at <= ?
                """;

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, userId, start, end);

        double weightedSum   = 0.0;
        double totalWeight   = 0.0;

        for (Map<String, Object> row : rows) {
            double budgetAmount = toDouble(row.get("budget_amount"));
            double spentAmount  = toDouble(row.get("spent_amount"));

            if (budgetAmount == 0) continue;

            // Read healthWeight from metadata JSONB — default 1.0 if missing
            double healthWeight = extractHealthWeight(row.get("metadata"));
            if (healthWeight == 0) continue;   // weight=0 excludes from average

            double adherence = clamp(100.0 * Math.max(0, 1 - spentAmount / budgetAmount));
            weightedSum  += adherence * healthWeight;
            totalWeight  += healthWeight;
        }

        if (totalWeight == 0) return 0.0;
        return clamp(weightedSum / totalWeight);
    }

    // ── goalProgressRate ──────────────────────────────────────────────────────

    private double computeGoalProgressRate(Long userId) {
        // Non-completed goals: deadline >= today AND currentAmount < targetAmount
        String sql = """
                SELECT current_amount, target_amount
                FROM financial_goals
                WHERE user_id = ?
                  AND deadline >= CURRENT_DATE
                  AND current_amount < target_amount
                """;

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, userId);

        if (rows.isEmpty()) return 0.0;

        double sum = 0.0;
        for (Map<String, Object> row : rows) {
            double current = toDouble(row.get("current_amount"));
            double target  = toDouble(row.get("target_amount"));
            if (target == 0) continue;
            sum += 100.0 * Math.min(1.0, current / target);
        }

        return clamp(sum / rows.size());
    }

    // ── accountLiquidityRate ──────────────────────────────────────────────────

    private double computeAccountLiquidityRate(Long userId,
                                               LocalDateTime start,
                                               LocalDateTime end,
                                               LocalDate startDate,
                                               LocalDate endDate) {
        // Sum of ACTIVE account balances
        String balanceSql = """
                SELECT COALESCE(SUM(balance), 0)
                FROM accounts
                WHERE user_id = ? AND status = 'ACTIVE'
                """;
        double totalBalance = toDouble(
                jdbcTemplate.queryForObject(balanceSql, Object.class, userId));

        // Sum of COMPLETED EXPENSE amounts in date range
        String expenseSql = """
                SELECT COALESCE(SUM(t.amount), 0)
                FROM transactions t
                JOIN accounts a ON t.account_id = a.id
                WHERE a.user_id = ?
                  AND t.status = 'COMPLETED'
                  AND t.type = 'EXPENSE'
                  AND t.transaction_date >= ?
                  AND t.transaction_date <= ?
                """;
        double totalExpenses = toDouble(
                jdbcTemplate.queryForObject(expenseSql, Object.class, userId, start, end));

        // No expenses → fully liquid
        if (totalExpenses == 0) return 100.0;

        long daysInRange = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        double monthlyAverage = totalExpenses * 30.0 / daysInRange;
        double threeMonthBuffer = 3 * monthlyAverage;

        return clamp(100.0 * Math.min(1.0, totalBalance / threeMonthBuffer));
    }

    // ── recommendations ───────────────────────────────────────────────────────

    private List<String> buildRecommendations(double savingsRate,
                                              double budgetAdherenceRate,
                                              double goalProgressRate,
                                              double accountLiquidityRate) {
        List<String> recs = new ArrayList<>();

        if (savingsRate < 50) {
            recs.add("Increase savings rate: income:expense ratio is low.");
        }
        if (budgetAdherenceRate < 50) {
            recs.add("Revisit budgets: several categories are overspending.");
        }
        if (goalProgressRate < 50) {
            recs.add("Set or update financial goals: progress is limited.");
        }
        if (accountLiquidityRate < 50) {
            recs.add("Build liquidity: accessible balance is below 3 months of expenses.");
        }
        if (recs.isEmpty()) {
            recs.add("Great financial health! Keep up the good work.");
        }
        return recs;
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private double clamp(double value) {
        return Math.max(0.0, Math.min(100.0, value));
    }

    private double toDouble(Object value) {
        if (value == null) return 0.0;
        if (value instanceof Number n) return n.doubleValue();
        try { return Double.parseDouble(value.toString()); }
        catch (NumberFormatException e) { return 0.0; }
    }

    @SuppressWarnings("unchecked")
    private double extractHealthWeight(Object metadataObj) {
        double defaultWeight = 1.0;
        if (metadataObj == null) return defaultWeight;

        try {
            Map<String, Object> metadata;
            if (metadataObj instanceof Map<?, ?> m) {
                metadata = (Map<String, Object>) m;
            } else {
                // If stored as JSON string, parse it
                String json = metadataObj.toString();
                if (json.contains("healthWeight")) {
                    // simple extraction without extra dependency
                    int idx = json.indexOf("healthWeight");
                    String sub = json.substring(idx + "healthWeight".length());
                    // sub looks like ":1.5," or ": 1.5,"
                    sub = sub.replaceAll("[^0-9.]", " ").trim();
                    String[] parts = sub.split("\\s+");
                    if (parts.length > 0 && !parts[0].isEmpty()) {
                        double w = Double.parseDouble(parts[0]);
                        return Math.max(0.0, Math.min(2.0, w)); // clamp [0,2]
                    }
                }
                return defaultWeight;
            }

            Object hw = metadata.get("healthWeight");
            if (hw == null) return defaultWeight;

            double weight = toDouble(hw);
            return Math.max(0.0, Math.min(2.0, weight)); // clamp [0,2]

        } catch (Exception e) {
            return defaultWeight;
        }
    }
}