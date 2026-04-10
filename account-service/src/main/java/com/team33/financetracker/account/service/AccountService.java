package com.team33.financetracker.account.service;

import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatus;
import com.team33.financetracker.account.repository.AccountRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class AccountService {

    @Autowired
    private AccountRepository accountRepository;

    public List<Account> searchAccounts(AccountStatus status, Double min, Double max) {
        if (min > max) {
            throw new IllegalArgumentException("Min balance cannot be greater than max balance");
        }
        return accountRepository.findByStatusAndBalanceBetweenOrderByBalanceDesc(status, min, max);
    }
    public Account createAccount(Account account) {
        return accountRepository.save(account);
    }
    public java.util.List<com.team33.financetracker.account.dto.TopAccountDTO> getTopAccounts(int limit) {
        java.util.List<Object[]> results = accountRepository.findTopBalanceAccounts(limit);
        return results.stream().map(row -> new com.team33.financetracker.account.dto.TopAccountDTO(
                ((Number) row[0]).longValue(),
                (String) row[1],
                (Double) row[2]
        )).toList();
    }
    public Account updateAccountDetails(Long id, java.util.Map<String, Object> newDetails) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found with id: " + id));

        java.util.Map<String, Object> existingDetails = account.getAccountDetails();
        if (existingDetails == null) {
            existingDetails = new java.util.HashMap<>();
        }

        existingDetails.putAll(newDetails);
        account.setAccountDetails(existingDetails);

        return accountRepository.save(account);
    }
}