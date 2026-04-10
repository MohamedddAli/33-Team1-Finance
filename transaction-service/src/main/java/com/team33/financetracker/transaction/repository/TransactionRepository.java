package com.team33.financetracker.transaction.repository;

import com.team33.financetracker.transaction.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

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
            @Param("amount") BigDecimal amount,
            @Param("txDate") LocalDate txDate
    );
}