package com.team33.financetracker.account.service;

import com.team33.financetracker.account.dto.TopAccountDTO;
import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.repository.AccountRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class AccountService {

    @Autowired
    private AccountRepository accountRepository;

    // Feature 2: Top Balance Report
    public List<TopAccountDTO> getTopAccounts(int limit) {
        return accountRepository.findTopBalanceAccounts(limit).stream()
                .map(row -> new TopAccountDTO(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        (Double) row[2]
                )).toList();
    }

    // 1. CREATE
    public Account createAccount(Account account) {
        return accountRepository.save(account);
    }

    // 2. READ ALL
    public List<Account> getAllAccounts() {
        return accountRepository.findAll();
    }

    // 3. READ ONE
    public Account getAccountById(Long id) {
        return accountRepository.findById(id).orElse(null);
    }

    // 4. DELETE
    public void deleteAccount(Long id) {
        accountRepository.deleteById(id);
    }
}