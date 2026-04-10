package com.team33.financetracker.account.repository;

import com.team33.financetracker.account.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    @Query(nativeQuery = true, value = "SELECT id, name, balance FROM accounts ORDER BY balance DESC LIMIT :limit")
    List<Object[]> findTopBalanceAccounts(int limit);
}