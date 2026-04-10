package com.team33.financetracker.account.controller;

import com.team33.financetracker.account.dto.VerifyStatementRequest;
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

    @GetMapping("/{id}")
    public Account getById(@PathVariable Long id) {
        return accountService.getAccountById(id);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        accountService.deleteAccount(id);
    }

    // S2-F8
    @PutMapping("/{accountId}/statements/{statementId}/verify")
    public ResponseEntity<Account> verifyStatement(
            @PathVariable Long accountId,
            @PathVariable Long statementId,
            @RequestBody VerifyStatementRequest request) {
        return ResponseEntity.ok(accountService.verifyStatement(
                accountId, statementId, request.getVerifiedBy()));
    }
}