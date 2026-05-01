package com.team33.financetracker.transaction.repository;

import com.team33.financetracker.transaction.model.TransactionSplit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TransactionSplitRepository extends JpaRepository<TransactionSplit, Long> {
}
