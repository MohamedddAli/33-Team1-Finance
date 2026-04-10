package com.team33.financetracker.transaction.repository;

import com.team33.financetracker.transaction.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    @Query(value =
            "SELECT * FROM transactions " +
            "WHERE metadata ->> :key = :value",
            nativeQuery = true)
    List<Transaction> findByMetadataField(
            @Param("key") String key,
            @Param("value") String value
    );
}