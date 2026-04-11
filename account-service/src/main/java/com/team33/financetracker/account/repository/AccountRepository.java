package com.team33.financetracker.account.repository;

import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    // S2-F5
    @Query(value = """
        SELECT * FROM accounts
        WHERE account_details ->> :key = :value
        AND (:status IS NULL OR status = :status)
        """, nativeQuery = true)
    List<Account> findByDetailField(
            @Param("key") String key,
            @Param("value") String value,
            @Param("status") String status
    );
}