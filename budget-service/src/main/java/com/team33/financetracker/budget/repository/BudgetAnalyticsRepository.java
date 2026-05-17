package com.team33.financetracker.budget.repository;

import com.team33.financetracker.budget.dto.NearLimitBudgetDto;
import com.team33.financetracker.budget.model.Budget;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class BudgetAnalyticsRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<NearLimitBudgetDto> findNearLimitBudgets(BigDecimal threshold, String status) {
        String sql = """
                SELECT b.id,
                       b.category,
                       b.budget_amount,
                       COALESCE(b.spent_amount, 0),
                       ROUND(((COALESCE(b.spent_amount, 0) / NULLIF(b.budget_amount, 0)) * 100)::numeric, 2),
                       COALESCE(b.budget_amount, 0) - COALESCE(b.spent_amount, 0)
                FROM budgets b
                WHERE b.budget_amount IS NOT NULL
                  AND b.budget_amount <> 0
                  AND (COALESCE(b.spent_amount, 0) / NULLIF(b.budget_amount, 0)) >= :threshold
                  AND (:status IS NULL OR b.status = :status)
                ORDER BY (COALESCE(b.spent_amount, 0) / NULLIF(b.budget_amount, 0)) DESC,
                         b.created_at DESC
                """;

        Query query = entityManager.createNativeQuery(sql)
                .setParameter("threshold", threshold)
                .setParameter("status", status);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = query.getResultList();

        return rows.stream()
                .map(this::mapNearLimitRow)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Budget> findBudgetsByMetadata(String key, String operator, String value) {
        String sql;

        if ("eq".equals(operator)) {
            sql = """
                    SELECT b.*
                    FROM budgets b
                    WHERE jsonb_extract_path_text(b.metadata, CAST(:key AS text)) = :value
                    ORDER BY b.created_at DESC
                    """;

            Query query = entityManager.createNativeQuery(sql, Budget.class)
                    .setParameter("key", key)
                    .setParameter("value", value);

            @SuppressWarnings("unchecked")
            List<Budget> budgets = query.getResultList();
            return budgets;
        }

        sql = """
                SELECT b.*
                FROM budgets b
                WHERE jsonb_exists(b.metadata, CAST(:key AS text))
                  AND jsonb_extract_path_text(b.metadata, CAST(:key AS text)) ~ '^-?[0-9]+(\\.[0-9]+)?$'
                  AND CAST(jsonb_extract_path_text(b.metadata, CAST(:key AS text)) AS numeric) %s CAST(:value AS numeric)
                ORDER BY b.created_at DESC
                """.formatted(resolveComparisonOperator(operator));

        Query query = entityManager.createNativeQuery(sql, Budget.class)
                .setParameter("key", key)
                .setParameter("value", value);

        @SuppressWarnings("unchecked")
        List<Budget> budgets = query.getResultList();
        return budgets;
    }

    private String resolveComparisonOperator(String operator) {
        return switch (operator) {
            case "gt" -> ">";
            case "lt" -> "<";
            default -> throw new IllegalArgumentException("Unsupported metadata operator: " + operator);
        };
    }

    private NearLimitBudgetDto mapNearLimitRow(Object[] row) {
        return new NearLimitBudgetDto(
                ((Number) row[0]).longValue(),
                "Unknown User",
                row[1] == null ? null : row[1].toString(),
                toBigDecimal(row[2]),
                toBigDecimal(row[3]),
                toBigDecimal(row[4]),
                toBigDecimal(row[5])
        );
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal bigDecimal) {
            return bigDecimal;
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        return new BigDecimal(value.toString());
    }

}
