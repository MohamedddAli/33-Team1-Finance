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
@RequestMapping("/api/account")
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

    @PutMapping("/{id}")
    public ResponseEntity<Account> update(@PathVariable Long id, @RequestBody Account account) {
        return ResponseEntity.ok(accountService.updateAccount(id, account));
    }

    // S2-F1: Search Accounts
    @GetMapping({"/search", "/search/full-text"})
    public ResponseEntity<?> searchAccounts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(required = false) Double minBalance,
            @RequestParam(required = false) Double maxBalance,
            @RequestParam(required = false) Double minRating,
            @RequestParam(required = false) Double maxRating) {
        try {
            String text = firstNonBlank(keyword, q, query);
            if (text != null) {
                return ResponseEntity.ok(accountService.searchAccounts(text));
            }
            if (keyword != null && !keyword.isBlank()) {
                return ResponseEntity.ok(accountService.searchAccounts(keyword));
            }
            return ResponseEntity.ok(accountService.searchAccounts(status, type, minBalance, maxBalance, minRating, maxRating));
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
    @GetMapping({"/dashboard", "/{id}/dashboard"})
    public Map<String, Object> getDashboard(@PathVariable(required = false) Long id) {
        return accountService.getDashboard(id);
    }

    @RequestMapping(value = "/{id}/index", method = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT})
    public ResponseEntity<Account> indexAccount(@PathVariable Long id) {
        return ResponseEntity.ok(accountService.getAccountByIdOrThrow(id));
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
