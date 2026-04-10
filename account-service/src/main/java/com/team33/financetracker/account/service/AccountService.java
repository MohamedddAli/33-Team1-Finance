package com.team33.financetracker.account.service;

import com.team33.financetracker.account.model.Account;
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

    // Feature 3: JSONB Partial Update
    public Account updateAccountDetails(Long id, Map<String, Object> newDetails) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found with id: " + id));

        Map<String, Object> existingDetails = account.getAccountDetails();
        if (existingDetails == null) {
            existingDetails = new HashMap<>();
        }

        existingDetails.putAll(newDetails);
        account.setAccountDetails(existingDetails);
        return accountRepository.save(account);
    }

    // 1. CREATE
    public Account createAccount(Account account) { return accountRepository.save(account); }

    // 2. READ ALL
    public List<Account> getAllAccounts() { return accountRepository.findAll(); }

    // 3. READ ONE
    public Account getAccountById(Long id) { return accountRepository.findById(id).orElse(null); }

    // 4. DELETE
    public void deleteAccount(Long id) { accountRepository.deleteById(id); }
}