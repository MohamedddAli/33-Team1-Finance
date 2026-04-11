package com.team33.financetracker.account.service;

import com.team33.financetracker.account.dto.TopAccountDTO;
import com.team33.financetracker.account.model.AccountStatus;
import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatus;
import com.team33.financetracker.account.repository.AccountRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Service
public class AccountService {

    @Autowired
    private AccountRepository accountRepository;

    // Feature 1: Search
    public List<Account> searchAccounts(AccountStatus status, Double min, Double max) {
        return accountRepository.findByStatusAndBalanceBetweenOrderByBalanceDesc(status, min, max);
    }

    // Feature 2: Top Report
    public List<TopAccountDTO> getTopAccounts(int limit) {
        return accountRepository.findTopBalanceAccounts(limit).stream()
                .map(row -> new TopAccountDTO(((Number) row[0]).longValue(), (String) row[1], (Double) row[2]))
                .toList();
    }

    // Feature 3: JSONB Update
    public Account updateAccountDetails(Long id, Map<String, Object> newDetails) {
        Account account = accountRepository.findById(id).orElseThrow(() -> new RuntimeException("Not found"));
        Map<String, Object> existing = account.getAccountDetails();
        if (existing == null) existing = new HashMap<>();
        existing.putAll(newDetails);
        account.setAccountDetails(existing);
        return accountRepository.save(account);
    }

    // Baseline CRUD
    public Account createAccount(Account account) { return accountRepository.save(account); }
    public List<Account> getAllAccounts() { return accountRepository.findAll(); }
    public Account getAccountById(Long id) { return accountRepository.findById(id).orElse(null); }
    public void deleteAccount(Long id) { accountRepository.deleteById(id); }
    // 4. DELETE
    public void deleteAccount(Long id) {
        accountRepository.deleteById(id);
    }

    public List<Account> searchAccounts(AccountStatus status, Double min, Double max) {
        if (min > max) {
            throw new IllegalArgumentException("Min balance cannot be greater than max balance");
        }
        return accountRepository.findByStatusAndBalanceBetweenOrderByBalanceDesc(status, min, max);
    }

}