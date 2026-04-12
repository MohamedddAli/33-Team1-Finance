package com.team33.financetracker.account.controller;

import com.team33.financetracker.account.dto.AccountStatementAlertDTO;
import com.team33.financetracker.account.dto.VerifyStatementRequest;
import com.team33.financetracker.account.dto.RateAccountRequest;
import com.team33.financetracker.account.dto.FreezeAccountRequest;
import com.team33.financetracker.account.dto.AccountSummaryDTO;
import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatus;
import com.team33.financetracker.account.service.AccountService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

import java.util.List;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    @Autowired
    private AccountService accountService;

    // Feature 2: Top Balance Report
    // 1. SEARCH (Move to top)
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

    // 2. REPORT (Move to top)
    @GetMapping("/reports/top-balance")
    public ResponseEntity<?> getTopBalanceReport(@RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(accountService.getTopAccounts(limit));
    }

    // Baseline CRUD: Create Account (Needed for testing)
    @PostMapping
    public ResponseEntity<Account> createAccount(@RequestBody Account account) {
        return ResponseEntity.ok(accountService.createAccount(account));
    }
    // 3. BASELINE CRUD (POST)
    @PostMapping
    public Account create(@RequestBody Account account) {
        return accountService.createAccount(account);
    }

    // 4. BASELINE CRUD (GET ALL)
    @GetMapping
    public List<Account> getAll() {
        return accountService.getAllAccounts();
    }

    // 5. BASELINE CRUD (GET BY ID) - MUST be below /search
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

    // 6. UPDATE JSONB
    @PutMapping("/{id}/details")
    public ResponseEntity<?> updateDetails(@PathVariable Long id, @RequestBody Map<String, Object> details) {
        try {
            return ResponseEntity.ok(accountService.updateAccountDetails(id, details));
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(e.getMessage());
        }
    }

    // 7. DELETE
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        accountService.deleteAccount(id);
    }

    // S2-F9
    @GetMapping("/statements/expired")
    public ResponseEntity<List<AccountStatementAlertDTO>> getAccountsWithExpiredStatements() {
        return ResponseEntity.ok(accountService.getAccountsWithExpiredStatements());
    // S2-F8
    @PutMapping("/{accountId}/statements/{statementId}/verify")
    public ResponseEntity<Account> verifyStatement(
            @PathVariable Long accountId,
            @PathVariable Long statementId,
            @RequestBody VerifyStatementRequest request) {
        return ResponseEntity.ok(accountService.verifyStatement(
                accountId, statementId, request.getVerifiedBy()));
    // S2-F7
    @PostMapping("/{id}/rate")
    public ResponseEntity<Void> rateAccount(
            @PathVariable Long id,
            @RequestBody RateAccountRequest request) {
        accountService.rateAccount(id, request.getStatementId(), request.getRating());
        return ResponseEntity.ok().build();
    // S2-F4
    @PutMapping("/{id}/freeze")
    public ResponseEntity<Void> freezeAccount(
            @PathVariable Long id,
            @RequestBody FreezeAccountRequest request) {
        accountService.freezeAccount(id, request.getStatus());
        return ResponseEntity.ok().build();
    // S2-F5
    @GetMapping("/details/search")
    public ResponseEntity<List<Account>> filterByDetailField(
            @RequestParam String key,
            @RequestParam String value,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(accountService.filterByDetailField(key, value, status));
    // S2-F3
    @GetMapping("/{id}/summary")
    public ResponseEntity<AccountSummaryDTO> getTransactionSummary(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(accountService.getTransactionSummary(id, startDate, endDate));
    }
}