package com.team33.financetracker.transaction.repository;

import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    @Query(value = "SELECT * FROM transactions t WHERE " +
           "(:status IS NULL OR t.status::text = :status) AND " +
           "t.transaction_date >= :startDate AND t.transaction_date <= :endDate " +
           "ORDER BY t.transaction_date DESC", nativeQuery = true)
    List<Transaction> findByStatusAndDateRange(
            @Param("status") String status,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Query(value = "SELECT role FROM users WHERE id = :userId", nativeQuery = true)
    String findUserRoleById(@Param("userId") Long userId);

    @Modifying
    @Query(value = "UPDATE account SET balance = balance + :amount WHERE id = :accountId", nativeQuery = true)
    void updateAccountBalance(@Param("accountId") Long accountId, @Param("amount") Double amount);

    @Query(value = "SELECT COUNT(*) FROM account WHERE id = :accountId", nativeQuery = true)
    int countAccountById(@Param("accountId") Long accountId);

    @Query(value = "SELECT COUNT(*) FROM transactions WHERE status IN ('PENDING', 'APPROVED') " +
                   "AND amount BETWEEN :minAmount AND :maxAmount", nativeQuery = true)
    int countSimilarActiveTransactions(@Param("minAmount") Double minAmount,
                                       @Param("maxAmount") Double maxAmount);

    @Modifying
    @Query(value =
            "UPDATE budgets " +
            "SET spent_amount = spent_amount + :amount " +
            "WHERE user_id = :userId " +
            "  AND category = :category " +
            "  AND start_date <= :txDate " +
            "  AND end_date >= :txDate " +
            "  AND status = 'ACTIVE'",
            nativeQuery = true)
    int addAmountToMatchingBudget(
            @Param("userId") Long userId,
            @Param("category") String category,
            @Param("amount") Double amount,
            @Param("txDate") LocalDate txDate
    );

    @Query(value =
            "SELECT * FROM transactions " +
            "WHERE metadata ->> :key = :value",
            nativeQuery = true)
    List<Transaction> findByMetadataField(
            @Param("key") String key,
            @Param("value") String value
    );

    @Query(value =
            "SELECT " +
            "  COUNT(*) AS total_transactions, " +
            "  COUNT(*) FILTER (WHERE status = 'COMPLETED') AS completed_transactions, " +
            "  COUNT(*) FILTER (WHERE status = 'VOIDED') AS voided_transactions, " +
            "  COALESCE(SUM(CASE WHEN status = 'COMPLETED' AND type = 'INCOME'  THEN amount ELSE 0 END), 0) AS total_income, " +
            "  COALESCE(SUM(CASE WHEN status = 'COMPLETED' AND type = 'EXPENSE' THEN amount ELSE 0 END), 0) AS total_expenses " +
            "FROM transactions " +
            "WHERE transaction_date >= :startDate " +
            "  AND transaction_date <= :endDate",
            nativeQuery = true)
    Object[] aggregateAnalytics(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Query(value =
            "SELECT category::text, COUNT(*) " +
            "FROM transactions " +
            "WHERE transaction_date >= :startDate AND transaction_date <= :endDate " +
            "GROUP BY category",
            nativeQuery = true)
    List<Object[]> countByCategory(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Query(value =
            "SELECT status::text, COUNT(*) " +
            "FROM transactions " +
            "WHERE transaction_date >= :startDate AND transaction_date <= :endDate " +
            "GROUP BY status",
            nativeQuery = true)
    List<Object[]> countByStatus(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Query(value =
            "SELECT " +
            "  category::text AS category, " +
            "  CASE WHEN type = 'INCOME' THEN 'INCOME_CATEGORY' ELSE 'EXPENSE_CATEGORY' END AS category_type, " +
            "  COUNT(*) AS score, " +
            "  COALESCE(AVG(amount), 0) AS average_amount " +
            "FROM transactions " +
            "WHERE user_id <> :userId " +
            "  AND status = 'COMPLETED' " +
            "  AND (:categoryType IS NULL OR " +
            "       (:categoryType = 'INCOME_CATEGORY' AND type = 'INCOME') OR " +
            "       (:categoryType = 'EXPENSE_CATEGORY' AND type = 'EXPENSE')) " +
            "  AND category IS NOT NULL " +
            "  AND category NOT IN (SELECT category FROM transactions WHERE user_id = :userId AND category IS NOT NULL) " +
            "GROUP BY category, type " +
            "ORDER BY score DESC, average_amount DESC " +
            "LIMIT :limit",
            nativeQuery = true)
    List<Object[]> findPopularCategoriesExcludingUser(
            @Param("userId") Long userId,
            @Param("limit") int limit,
            @Param("categoryType") String categoryType
    );

    @Query(value =
            "SELECT " +
            "  t.category::text AS category, " +
            "  CASE WHEN t.type = 'INCOME' THEN 'INCOME_CATEGORY' ELSE 'EXPENSE_CATEGORY' END AS category_type, " +
            "  COUNT(*) AS score, " +
            "  COALESCE(AVG(t.amount), 0) AS average_amount " +
            "FROM transactions t " +
            "LEFT JOIN account a ON t.account_id = a.id " +
            "WHERE COALESCE(t.user_id, a.user_id) <> :userId " +
            "  AND t.status = 'COMPLETED' " +
            "  AND (:categoryType IS NULL OR " +
            "       (:categoryType = 'INCOME_CATEGORY' AND t.type = 'INCOME') OR " +
            "       (:categoryType = 'EXPENSE_CATEGORY' AND t.type = 'EXPENSE')) " +
            "  AND t.category IS NOT NULL " +
            "  AND t.category NOT IN ( " +
            "      SELECT t2.category FROM transactions t2 " +
            "      LEFT JOIN account a2 ON t2.account_id = a2.id " +
            "      WHERE COALESCE(t2.user_id, a2.user_id) = :userId " +
            "        AND t2.category IS NOT NULL " +
            "  ) " +
            "GROUP BY t.category, t.type " +
            "ORDER BY score DESC, average_amount DESC " +
            "LIMIT :limit",
            nativeQuery = true)
    List<Object[]> findPopularCategoriesExcludingEffectiveUser(
            @Param("userId") Long userId,
            @Param("limit") int limit,
            @Param("categoryType") String categoryType
    );

    @Query(value =
            "SELECT " +
            "  t.category::text AS category, " +
            "  CASE WHEN t.type = 'INCOME' THEN 'INCOME_CATEGORY' ELSE 'EXPENSE_CATEGORY' END AS category_type, " +
            "  COUNT(*) AS score, " +
            "  COALESCE(AVG(t.amount), 0) AS average_amount " +
            "FROM transactions t " +
            "LEFT JOIN account a ON t.account_id = a.id " +
            "WHERE COALESCE(t.user_id, a.user_id) <> :userId " +
            "  AND (:categoryType IS NULL OR " +
            "       (:categoryType = 'INCOME_CATEGORY' AND t.type = 'INCOME') OR " +
            "       (:categoryType = 'EXPENSE_CATEGORY' AND t.type = 'EXPENSE')) " +
            "  AND t.category IS NOT NULL " +
            "  AND t.category NOT IN ( " +
            "      SELECT t2.category FROM transactions t2 " +
            "      LEFT JOIN account a2 ON t2.account_id = a2.id " +
            "      WHERE COALESCE(t2.user_id, a2.user_id) = :userId " +
            "        AND t2.category IS NOT NULL " +
            "  ) " +
            "GROUP BY t.category, t.type " +
            "ORDER BY score DESC, average_amount DESC " +
            "LIMIT :limit",
            nativeQuery = true)
    List<Object[]> findPopularCategoriesExcludingEffectiveUserAnyStatus(
            @Param("userId") Long userId,
            @Param("limit") int limit,
            @Param("categoryType") String categoryType
    );

    @Query(value =
            "SELECT COUNT(*) FROM transactions " +
            "WHERE user_id = :userId AND status = 'COMPLETED'",
            nativeQuery = true)
    int countCompletedTransactionsByUser(@Param("userId") Long userId);

    @Query(value =
            "SELECT COUNT(*) FROM transactions t " +
            "LEFT JOIN account a ON t.account_id = a.id " +
            "WHERE COALESCE(t.user_id, a.user_id) = :userId " +
            "  AND t.status = 'COMPLETED'",
            nativeQuery = true)
    int countCompletedTransactionsByEffectiveUser(@Param("userId") Long userId);

    @Query(value =
            "SELECT DISTINCT category::text FROM transactions " +
            "WHERE user_id = :userId AND category IS NOT NULL",
            nativeQuery = true)
    List<String> findCategoryNamesByUser(@Param("userId") Long userId);

    @Query(value =
            "SELECT DISTINCT t.category::text FROM transactions t " +
            "LEFT JOIN account a ON t.account_id = a.id " +
            "WHERE COALESCE(t.user_id, a.user_id) = :userId " +
            "  AND t.category IS NOT NULL",
            nativeQuery = true)
    List<String> findCategoryNamesByEffectiveUser(@Param("userId") Long userId);

    @Query(value = "SELECT COUNT(*) FROM account WHERE user_id = :userId", nativeQuery = true)
    int countAccountsByUser(@Param("userId") Long userId);

    @Query(value =
            "SELECT u.id, u.name, u.preferences " +
            "FROM transactions t " +
            "JOIN users u ON t.user_id = u.id " +
            "WHERE t.id = :transactionId",
            nativeQuery = true)
    List<Object[]> findUserDetailsByTransactionId(@Param("transactionId") Long transactionId);
}
