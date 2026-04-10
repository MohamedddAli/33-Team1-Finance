package com.team33.financetracker.account.repository;

import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {
    // This gets the top N accounts by balance
    @org.springframework.data.jpa.repository.Query(nativeQuery = true, value =
            "SELECT id, name, balance FROM accounts ORDER BY balance DESC LIMIT :limit")
    java.util.List<Object[]> findTopBalanceAccounts(int limit);
    // This finds accounts by status and balance range, ordered by balance descending
    List<Account> findByStatusAndBalanceBetweenOrderByBalanceDesc(
            AccountStatus status, Double minBalance, Double maxBalance

    );
}