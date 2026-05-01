package com.team33.financetracker.budget.repository;

import com.team33.financetracker.budget.dto.NearLimitBudgetDto;
import com.team33.financetracker.budget.model.Budget;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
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
                       %s,
                       b.category,
                       b.budget_amount,
                       COALESCE(b.spent_amount, 0),
                       ROUND(((COALESCE(b.spent_amount, 0) / NULLIF(b.budget_amount, 0)) * 100)::numeric, 2),
                       COALESCE(b.budget_amount, 0) - COALESCE(b.spent_amount, 0)
                FROM budgets b
                JOIN users u ON u.id = b.user_id
                WHERE b.budget_amount IS NOT NULL
                  AND b.budget_amount <> 0
                  AND (COALESCE(b.spent_amount, 0) / NULLIF(b.budget_amount, 0)) >= :threshold
                """.formatted(resolveUserNameExpression());

        if (status != null) {
            sql += " AND b.status = :status";
        }

        sql += """
                
                ORDER BY (COALESCE(b.spent_amount, 0) / NULLIF(b.budget_amount, 0)) DESC,
                         b.created_at DESC
                """;

        Query query = entityManager.createNativeQuery(sql)
                .setParameter("threshold", threshold);

        if (status != null) {
            query.setParameter("status", status);
        }

        @SuppressWarnings("unchecked")
        List<Object[]> rows = query.getResultList();

        return rows.stream()
                .map(this::mapRow)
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

    private NearLimitBudgetDto mapRow(Object[] row) {
        return new NearLimitBudgetDto(
                ((Number) row[0]).longValue(),
                row[1] == null ? null : row[1].toString(),
                row[2] == null ? null : row[2].toString(),
                toBigDecimal(row[3]),
                toBigDecimal(row[4]),
                toBigDecimal(row[5]),
                toBigDecimal(row[6])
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

    private String resolveUserNameExpression() {
        Set<String> userColumns = loadUserColumns();

        for (String candidate : List.of("name", "user_name", "username", "full_name")) {
            if (userColumns.contains(candidate)) {
                return "CAST(u." + candidate + " AS text)";
            }
        }

        return "CAST(u.id AS text)";
    }

    private String resolveComparisonOperator(String operator) {
        return switch (operator) {
            case "gt" -> ">";
            case "lt" -> "<";
            default -> throw new IllegalArgumentException("Unsupported metadata operator: " + operator);
        };
    }

    private Set<String> loadUserColumns() {
        @SuppressWarnings("unchecked")
        List<String> columns = entityManager.createNativeQuery("""
                SELECT column_name
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'users'
                """)
                .getResultList();

        return new LinkedHashSet<>(columns);
    }
}
