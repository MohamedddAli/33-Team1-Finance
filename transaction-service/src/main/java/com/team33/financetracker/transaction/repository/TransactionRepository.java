package com.team33.financetracker.transaction.repository;

import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    @Query("SELECT t FROM Transaction t WHERE " +
           "(:status IS NULL OR t.status = :status) AND " +
           "t.transactionDate >= :startDate AND t.transactionDate <= :endDate " +
           "ORDER BY t.transactionDate DESC")
    List<Transaction> findByStatusAndDateRange(
            @Param("status") TransactionStatus status,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Query(value = "SELECT role FROM users WHERE id = :userId", nativeQuery = true)
    String findUserRoleById(@Param("userId") Long userId);

    @Query(value = "SELECT COUNT(*) FROM transactions WHERE status IN ('PENDING', 'APPROVED') " +
                   "AND amount BETWEEN :minAmount AND :maxAmount", nativeQuery = true)
    int countSimilarActiveTransactions(@Param("minAmount") Double minAmount,
                                       @Param("maxAmount") Double maxAmount);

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
            "SELECT u.id, u.name, u.preferences " +
            "FROM transactions t " +
            "JOIN accounts a ON t.account_id = a.id " +
            "JOIN users u ON a.user_id = u.id " +
            "WHERE t.id = :transactionId",
            nativeQuery = true)
    List<Object[]> findUserDetailsByTransactionId(@Param("transactionId") Long transactionId);

    @Query(value =
            "SELECT " +
            "  COUNT(*) AS total_transactions, " +
            "  COUNT(*) FILTER (WHERE status = 'COMPLETED') AS completed_transactions, " +
            "  COUNT(*) FILTER (WHERE status = 'VOIDED') AS voided_transactions, " +
            "  COALESCE(SUM(CASE WHEN status = 'COMPLETED' AND type = 'INCOME'  THEN amount ELSE 0 END), 0) AS total_income, " +
            "  COALESCE(SUM(CASE WHEN status = 'COMPLETED' AND type = 'EXPENSE' THEN amount ELSE 0 END), 0) AS total_expenses " +
            "FROM transactions " +
            "WHERE user_id = :userId",
            nativeQuery = true)
    Object[] getUserTransactionSummary(@Param("userId") Long userId);

    @Query(value =
            "SELECT " +
            "  COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE -amount END), 0) AS net_savings, " +
            "  COUNT(*) AS transaction_count " +
            "FROM transactions " +
            "WHERE user_id = :userId " +
            "  AND status = 'COMPLETED' " +
            "  AND transaction_date >= :startDate " +
            "  AND transaction_date <= :endDate",
            nativeQuery = true)
    Object[] getNetIncome(
            @Param("userId") Long userId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Query(value =
            "SELECT COUNT(*) FROM transactions " +
            "WHERE user_id = :userId AND status = 'COMPLETED'",
            nativeQuery = true)
    long countCompletedByUserId(@Param("userId") Long userId);

    @Query(value =
            "SELECT " +
            "  COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END), 0) AS total_deposits, " +
            "  COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END), 0) AS total_withdrawals, " +
            "  COUNT(*) AS transaction_count " +
            "FROM transactions " +
            "WHERE account_id = :accountId " +
            "  AND (:startDate IS NULL OR transaction_date >= :startDate) " +
            "  AND (:endDate IS NULL OR transaction_date <= :endDate)",
            nativeQuery = true)
    Object[] getAccountTransactionSummary(
            @Param("accountId") Long accountId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Query(value =
            "SELECT COUNT(*) FROM transactions " +
            "WHERE (account_id = :accountId OR to_account_id = :accountId) " +
            "  AND status = 'PENDING'",
            nativeQuery = true)
    int countPendingByAccountId(@Param("accountId") Long accountId);

    // ── Saga atomic state-conditional UPDATEs (Critical Rule §16.11) ─────────
    // Each method updates `status` only when the row currently holds the
    // expected precondition status. A row count of 0 means another consumer or
    // a duplicate delivery already transitioned the row — caller must treat
    // that as an idempotent no-op, not an error.

    @Modifying
    @Query("UPDATE Transaction t SET t.status = :next " +
           "WHERE t.id = :id AND t.status = :expected")
    int atomicTransitionStatus(@Param("id") Long id,
                               @Param("expected") TransactionStatus expected,
                               @Param("next") TransactionStatus next);

    // Multi-source variant used to absorb the report.initiated/report.completed
    // race (separate consumer threads, Postgres READ_COMMITTED re-evaluates the
    // predicate after lock release so two sequential single-state updates BOTH
    // miss). A single UPDATE with IN re-evaluates against either acceptable
    // source state.
    @Modifying
    @Query("UPDATE Transaction t SET t.status = :next " +
           "WHERE t.id = :id AND t.status IN :expected")
    int atomicTransitionStatusFromAny(@Param("id") Long id,
                                      @Param("expected") java.util.Collection<TransactionStatus> expected,
                                      @Param("next") TransactionStatus next);

    @Modifying
    @Query(value = "UPDATE transactions SET status = 'VOIDED' WHERE user_id = :userId AND status = 'PENDING'", nativeQuery = true)
    int voidPendingTransactionsForUser(@Param("userId") Long userId);

    @Modifying
    @Query(value = "UPDATE transactions SET status = 'VOIDED' WHERE account_id = :accountId AND status = 'PENDING'", nativeQuery = true)
    int voidPendingTransactionsForAccount(@Param("accountId") Long accountId);

    @Modifying
    @Query(value = "UPDATE transactions SET status = 'REPORTED' WHERE id = :txnId AND status = 'REPORT_PENDING'", nativeQuery = true)
    int markTransactionReported(@Param("txnId") Long txnId);

    @Modifying
    @Query(value = "UPDATE transactions SET status = :status WHERE id = :txnId", nativeQuery = true)
    int updateTransactionStatus(@Param("txnId") Long txnId, @Param("status") String status);
}
