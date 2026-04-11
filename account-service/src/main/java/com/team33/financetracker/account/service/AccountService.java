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
import org.springframework.transaction.annotation.Transactional;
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

    // S2-F4
    @Transactional
    public void freezeAccount(Long accountId, String requestedStatus) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found with id: " + accountId));

        if ("FROZEN".equalsIgnoreCase(requestedStatus)) {
            Long pendingCount = accountRepository.countPendingTransactions(accountId);
            if (pendingCount != null && pendingCount > 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Cannot freeze account: there are " + pendingCount + " pending transaction(s).");
            }
        }

        account.setStatus(AccountStatus.valueOf(requestedStatus.toUpperCase()));
        accountRepository.save(account);
    }
}