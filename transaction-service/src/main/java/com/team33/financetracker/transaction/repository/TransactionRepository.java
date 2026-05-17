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

    @Modifying
    @Query(value = "UPDATE accounts SET balance = balance + :amount WHERE id = :accountId", nativeQuery = true)
    void updateAccountBalance(@Param("accountId") Long accountId, @Param("amount") Double amount);

    @Query(value = "SELECT COUNT(*) FROM accounts WHERE id = :accountId", nativeQuery = true)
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
            "SELECT u.id, u.name, u.preferences " +
            "FROM transactions t " +
            "JOIN accounts a ON t.account_id = a.id " +
            "JOIN users u ON a.user_id = u.id " +
            "WHERE t.id = :transactionId",
            nativeQuery = true)
    List<Object[]> findUserDetailsByTransactionId(@Param("transactionId") Long transactionId);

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
