package com.team33.financetracker.reporting.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Repository
public class ReportingAnalyticsRepository {

    private final JdbcTemplate jdbcTemplate;

    public ReportingAnalyticsRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean existsUserById(Long userId) {
        String sql = "SELECT COUNT(1) FROM users WHERE id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, userId);
        return count != null && count > 0;
    }

    public Double getIncomeTotal(Long userId, LocalDateTime start, LocalDateTime end) {
        String sql = "SELECT SUM(amount) FROM transactions " +
                "WHERE user_id = ? AND status = 'COMPLETED' AND type = 'INCOME' " +
                "AND transaction_date >= ? AND transaction_date <= ?";
        Double sum = jdbcTemplate.queryForObject(sql, Double.class, userId, start, end);
        return sum != null ? sum : 0.0;
    }

    public Double getExpenseTotal(Long userId, LocalDateTime start, LocalDateTime end) {
        String sql = "SELECT SUM(amount) FROM transactions " +
                "WHERE user_id = ? AND status = 'COMPLETED' AND type = 'EXPENSE' " +
                "AND transaction_date >= ? AND transaction_date <= ?";
        Double sum = jdbcTemplate.queryForObject(sql, Double.class, userId, start, end);
        return sum != null ? sum : 0.0;
    }

    public Double getActiveAccountBalance(Long userId) {
        String sql = "SELECT SUM(balance) FROM accounts WHERE user_id = ? AND status = 'ACTIVE'";
        Double sum = jdbcTemplate.queryForObject(sql, Double.class, userId);
        return sum != null ? sum : 0.0;
    }

    public List<Map<String, Object>> getBudgetAdherenceRows(Long userId, LocalDateTime start, LocalDateTime end) {
        String sql = "SELECT budget_amount, spent_amount, metadata->>'healthWeight' AS healthWeight " +
                "FROM budgets " +
                "WHERE user_id = ? AND created_at >= ? AND created_at <= ?";
        return jdbcTemplate.queryForList(sql, userId, start, end);
    }

    public List<Map<String, Object>> getGoalProgressRows(Long userId, LocalDate today) {
        String sql = "SELECT current_amount, target_amount, deadline " +
                "FROM financial_goals " +
                "WHERE user_id = ? AND target_amount > 0 AND deadline >= ? AND current_amount < target_amount";
        return jdbcTemplate.queryForList(sql, userId, today);
    }
}
