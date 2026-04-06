package com.team33.financetracker.transaction.repository;

import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    @Query("SELECT t FROM Transaction t WHERE " +
           "(:status IS NULL OR t.status = :status) AND " +
           "t.transactionDate >= :startDate AND t.transactionDate <= :endDate " +
           "ORDER BY t.transactionDate DESC")
    List<Transaction> findByStatusAndDateRange(
            @Param("status") TransactionStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query(value = "SELECT role FROM users WHERE id = :userId", nativeQuery = true)
    String findUserRoleById(@Param("userId") Long userId);

    @Modifying
    @Query(value = "UPDATE accounts SET balance = balance + :amount WHERE id = :accountId", nativeQuery = true)
    void updateAccountBalance(@Param("accountId") Long accountId, @Param("amount") BigDecimal amount);

    @Query(value = "SELECT COUNT(*) FROM accounts WHERE id = :accountId", nativeQuery = true)
    int countAccountById(@Param("accountId") Long accountId);

    @Query(value = "SELECT COUNT(*) FROM transactions WHERE status IN ('PENDING', 'APPROVED') " +
                   "AND amount BETWEEN :minAmount AND :maxAmount", nativeQuery = true)
    int countSimilarActiveTransactions(@Param("minAmount") BigDecimal minAmount,
                                       @Param("maxAmount") BigDecimal maxAmount);
}
