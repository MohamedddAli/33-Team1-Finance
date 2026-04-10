package com.team33.financetracker.transaction.repository;

import com.team33.financetracker.transaction.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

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
}