package com.team33.financetracker.account.repository;

import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    // Add this line back to the file:
    List<Account> findByStatusAndBalanceBetweenOrderByBalanceDesc(
            AccountStatus status, Double minBalance, Double maxBalance
    );
}