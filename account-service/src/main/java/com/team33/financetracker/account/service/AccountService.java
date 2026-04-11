package com.team33.financetracker.account.service;

import com.team33.financetracker.account.dto.AccountSummaryDTO;
import com.team33.financetracker.account.dto.TopAccountDTO;
import com.team33.financetracker.account.model.AccountStatus;
import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatus;
import com.team33.financetracker.account.repository.AccountRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Service
public class AccountService {

    @Autowired
    private AccountRepository accountRepository;

    // CREATE
    public Account createAccount(Account account) {
        return accountRepository.save(account);
    }

    // READ ALL
    public List<Account> getAllAccounts() {
        return accountRepository.findAll();
    }

    // READ ONE
    public Account getAccountById(Long id) {
        return accountRepository.findById(id).orElse(null);
    }

    // DELETE
    public void deleteAccount(Long id) {
        accountRepository.deleteById(id);
    }

    // S2-F5
    public List<Account> filterByDetailField(String key, String value, String status) {
        return accountRepository.findByDetailField(key, value, status);
    }
}