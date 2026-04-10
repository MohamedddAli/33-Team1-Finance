package com.team33.financetracker.account.controller;

import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatus;
import com.team33.financetracker.account.service.AccountService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {
    @PutMapping("/{id}/details")
    public ResponseEntity<?> updateDetails(
            @PathVariable Long id,
            @RequestBody java.util.Map<String, Object> details) {
        try {
            Account updatedAccount = accountService.updateAccountDetails(id, details);
            return ResponseEntity.ok(updatedAccount);
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(e.getMessage());
        }
    }
    @GetMapping("/reports/top-balance")
    public ResponseEntity<?> getTopBalanceReport(@RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(accountService.getTopAccounts(limit));
    }

    @Autowired
    private AccountService accountService;

    @GetMapping("/search")
    public ResponseEntity<?> searchAccounts(
            @RequestParam AccountStatus status,
            @RequestParam Double minBalance,
            @RequestParam Double maxBalance) {
        try {
            List<Account> results = accountService.searchAccounts(status, minBalance, maxBalance);
            return ResponseEntity.ok(results);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(400).body(e.getMessage());
        }
    }
    @PostMapping
    public ResponseEntity<Account> createAccount(@RequestBody Account account) {
        return ResponseEntity.ok(accountService.createAccount(account));
    }
}