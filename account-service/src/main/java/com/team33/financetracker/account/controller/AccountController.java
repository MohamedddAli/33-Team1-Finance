package com.team33.financetracker.account.controller;

import com.team33.financetracker.account.dto.AccountStatementAlertDTO;
import com.team33.financetracker.account.dto.AccountSummaryDTO;
import com.team33.financetracker.account.dto.FreezeAccountRequest;
import com.team33.financetracker.account.dto.RateAccountRequest;
import com.team33.financetracker.account.dto.VerifyStatementRequest;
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
@RequestMapping({"/api/accounts", "/api/account"})
public class AccountController {

    @Autowired
    private AccountService accountService;

    // CRUD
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

    // S2-F1: Search Accounts
    @GetMapping("/search")
    public ResponseEntity<?> searchAccounts(
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(required = false) Double minBalance,
            @RequestParam(required = false) Double maxBalance) {
        try {
            return ResponseEntity.ok(accountService.searchAccounts(status, minBalance, maxBalance));
        } catch (Exception e) {
            return ResponseEntity.status(400).body(e.getMessage());
        }
    }

    // S2-F2: Update Account Details
    @PutMapping("/{id}/details")
    public ResponseEntity<Account> updateAccountDetails(
            @PathVariable Long id,
            @RequestBody Map<String, Object> newDetails) {
        return ResponseEntity.ok(accountService.updateAccountDetails(id, newDetails));
    }

    // S2-F3: Transaction Summary
    @GetMapping("/{id}/summary")
    public ResponseEntity<AccountSummaryDTO> getTransactionSummary(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(accountService.getTransactionSummary(id, startDate, endDate));
    }

    // S2-F4: Freeze Account
    @PutMapping("/{id}/freeze")
    public ResponseEntity<Void> freezeAccount(
            @PathVariable Long id,
            @RequestBody FreezeAccountRequest request) {
        accountService.freezeAccount(id, request.getStatus());
        return ResponseEntity.ok().build();
    }

    // S2-F5: Filter by Detail Field
    @GetMapping("/details/search")
    public ResponseEntity<List<Account>> filterByDetailField(
            @RequestParam String key,
            @RequestParam String value,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(accountService.filterByDetailField(key, value, status));
    }

    // S2-F6: Top Balance Report
    @GetMapping("/reports/top-balance")
    public ResponseEntity<?> getTopBalanceReport(@RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(accountService.getTopAccounts(limit));
    }

    // S2-F7: Rate Account
    @PostMapping("/{id}/rate")
    public ResponseEntity<Void> rateAccount(
            @PathVariable Long id,
            @RequestBody RateAccountRequest request) {
        accountService.rateAccount(id, request.getStatementId(), request.getRating());
        return ResponseEntity.ok().build();
    }

    // S2-F8: Verify Statement
    @PutMapping("/{accountId}/statements/{statementId}/verify")
    public ResponseEntity<Account> verifyStatement(
            @PathVariable Long accountId,
            @PathVariable Long statementId,
            @RequestBody VerifyStatementRequest request) {
        return ResponseEntity.ok(accountService.verifyStatement(
            accountId, statementId, request.getVerifiedBy()));
    }

    // S2-F9: Expired Statements
    @GetMapping("/statements/expired")
    public ResponseEntity<List<AccountStatementAlertDTO>> getAccountsWithExpiredStatements() {
        return ResponseEntity.ok(accountService.getAccountsWithExpiredStatements());
    }

    @GetMapping("/dashboard")
    public Map<String, Object> getDashboard() {
        return accountService.getDashboard();
    }

    @GetMapping("/{id}/dashboard")
    public Map<String, Object> getDashboardByAccount(@PathVariable Long id) {
        accountService.getAccountById(id);
        return accountService.getDashboard();
    }
}
