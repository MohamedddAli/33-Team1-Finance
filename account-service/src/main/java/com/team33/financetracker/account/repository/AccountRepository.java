package com.team33.financetracker.account.repository;

import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    // S2-F4
    @Query(value = """
        SELECT COUNT(*) FROM transactions
        WHERE account_id = :accountId
          AND status = 'PENDING'
        """, nativeQuery = true)
    Long countPendingTransactions(@Param("accountId") Long accountId);
}