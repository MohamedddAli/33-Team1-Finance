package com.team33.financetracker.account.repository;

import com.team33.financetracker.account.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    // S2-F9
    @Query(value = """
        SELECT DISTINCT a.* FROM accounts a
        JOIN account_statements s ON s.account_id = a.id
        WHERE s.expiry_date < CURRENT_DATE
        """, nativeQuery = true)
    List<Account> findAccountsWithExpiredStatements();
}