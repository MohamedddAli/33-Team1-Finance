package com.team33.financetracker.account.repository;

import com.team33.financetracker.account.model.AccountStatement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AccountStatementRepository extends JpaRepository<AccountStatement, Long> {

    long countByAccountId(Long accountId);
}