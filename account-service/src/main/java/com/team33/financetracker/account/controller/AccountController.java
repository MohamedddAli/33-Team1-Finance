package com.team33.financetracker.account.controller;

import com.team33.financetracker.account.dto.RateAccountRequest;
import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatus;
import com.team33.financetracker.account.service.AccountService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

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

    // CRUD: Create
    @PostMapping
    public Account create(@RequestBody Account account) {
        return accountService.createAccount(account);
    }

    // CRUD: Read All
    @GetMapping
    public List<Account> getAll() {
        return accountService.getAllAccounts();
    }

    // CRUD: Read One
    @GetMapping("/{id}")
    public Account getById(@PathVariable Long id) {
        return accountService.getAccountById(id);
    }

    // CRUD: Delete
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        accountService.deleteAccount(id);
    }

    // S2-F7
    @PostMapping("/{id}/rate")
    public ResponseEntity<Void> rateAccount(
            @PathVariable Long id,
            @RequestBody RateAccountRequest request) {
        accountService.rateAccount(id, request.getStatementId(), request.getRating());
        return ResponseEntity.ok().build();
    }
}