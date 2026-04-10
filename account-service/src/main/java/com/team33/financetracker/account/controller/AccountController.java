package com.team33.financetracker.account.controller;

import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.service.AccountService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    @Autowired
    private AccountService accountService;

    // Feature 2: Top Balance Report
    @GetMapping("/reports/top-balance")
    public ResponseEntity<?> getTopBalanceReport(@RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(accountService.getTopAccounts(limit));
    }

    // Baseline CRUD: Create Account (Needed for testing)
    @PostMapping
    public ResponseEntity<Account> createAccount(@RequestBody Account account) {
        return ResponseEntity.ok(accountService.createAccount(account));
    }
}