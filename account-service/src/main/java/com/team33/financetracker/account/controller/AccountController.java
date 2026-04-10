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

    @PostMapping
    public Account create(@RequestBody Account account) {
        return accountService.createAccount(account);
    }

    @GetMapping
    public List<Account> getAll() {
        return accountService.getAllAccounts();
    }

    @GetMapping("/search")
    public ResponseEntity<?> searchAccounts(
            @RequestParam com.team33.financetracker.account.model.AccountStatus status,
            @RequestParam Double minBalance,
            @RequestParam Double maxBalance) {
        try {
            return ResponseEntity.ok(accountService.searchAccounts(status, minBalance, maxBalance));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(400).body(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public Account getById(@PathVariable Long id) {
        return accountService.getAccountById(id);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        accountService.deleteAccount(id);
    }

}