package com.team33.financetracker.account.repository;

import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    @Query(nativeQuery = true, value = "SELECT id, name, balance FROM accounts ORDER BY balance DESC LIMIT :limit")
    List<Object[]> findTopBalanceAccounts(int limit);
    // For Feature 1: Search
    List<Account> findByStatusAndBalanceBetweenOrderByBalanceDesc(AccountStatus status, Double min, Double max);

    // For Feature 2: Report
    @Query(nativeQuery = true, value = "SELECT id, name, balance FROM accounts ORDER BY balance DESC LIMIT :limit")
    List<Object[]> findTopBalanceAccounts(int limit);
    List<Account> findByStatusAndBalanceBetweenOrderByBalanceDesc(AccountStatus status, Double minBalance, Double maxBalance);
}