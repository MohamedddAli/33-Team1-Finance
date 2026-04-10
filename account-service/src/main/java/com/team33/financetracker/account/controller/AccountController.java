package com.team33.financetracker.account.controller;

import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.service.AccountService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    @Autowired
    private AccountService accountService;

    // Feature 3: Update JSONB Details
    @PutMapping("/{id}/details")
    public ResponseEntity<?> updateDetails(@PathVariable Long id, @RequestBody Map<String, Object> details) {
        try {
            return ResponseEntity.ok(accountService.updateAccountDetails(id, details));
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(e.getMessage());
        }
    }

    // CRUD Endpoints
    @PostMapping
    public Account create(@RequestBody Account account) { return accountService.createAccount(account); }

    @GetMapping
    public List<Account> getAll() { return accountService.getAllAccounts(); }

    @GetMapping("/{id}")
    public Account getById(@PathVariable Long id) { return accountService.getAccountById(id); }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) { accountService.deleteAccount(id); }
}