package com.team33.financetracker.account.controller;

import com.team33.financetracker.account.dto.AccountBalanceSummaryDTO;
import com.team33.financetracker.account.dto.AccountDashboardDTO;
import com.team33.financetracker.account.dto.AccountStatementAlertDTO;
import com.team33.financetracker.account.dto.AccountSummaryDTO;
import com.team33.financetracker.account.dto.AccountsExistDTO;
import com.team33.financetracker.account.dto.FreezeAccountRequest;
import com.team33.financetracker.account.dto.OwnerDTO;
import com.team33.financetracker.account.dto.RateAccountRequest;
import com.team33.financetracker.account.dto.VerifyStatementRequest;
import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountDocument;
import com.team33.financetracker.account.model.AccountStatus;
import com.team33.financetracker.account.service.AccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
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

    // ── CRUD ──────────────────────────────────────────────────────────────────

    @PostMapping
    public Account create(@Valid @RequestBody Account account) {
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
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        accountService.deleteAccount(id);
        return ResponseEntity.noContent().build();
    }

    // ── S2-F1: Search Accounts (status + balance range) ──────────────────────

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

    // ── S2-F2: Update Account Details ─────────────────────────────────────────

    @PutMapping("/{id}/details")
    public ResponseEntity<Account> updateAccountDetails(
            @PathVariable Long id,
            @RequestBody Map<String, Object> newDetails) {
        return ResponseEntity.ok(accountService.updateAccountDetails(id, newDetails));
    }

    // ── S2-F3 lookups ─────────────────────────────────────────────────────────

    @GetMapping("/{id}/owner")
    public ResponseEntity<OwnerDTO> getAccountOwner(@PathVariable Long id) {
        return ResponseEntity.ok(accountService.getAccountOwner(id));
    }

    @GetMapping("/exists")
    public ResponseEntity<AccountsExistDTO> accountsExist(@RequestParam List<Long> ids) {
        return ResponseEntity.ok(accountService.accountsExist(ids));
    }

    @GetMapping("/user/{userId}/balance-summary")
    public ResponseEntity<AccountBalanceSummaryDTO> getBalanceSummary(@PathVariable Long userId) {
        return ResponseEntity.ok(accountService.getBalanceSummary(userId));
    }

    // ── S2-F3: Transaction Summary ────────────────────────────────────────────

    @GetMapping("/{id}/summary")
    public ResponseEntity<AccountSummaryDTO> getTransactionSummary(
            @PathVariable Long id,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return ResponseEntity.ok(accountService.getTransactionSummary(id, startDate, endDate));
    }

    // ── S2-F4: Freeze Account ─────────────────────────────────────────────────

    @PutMapping("/{id}/freeze")
    public ResponseEntity<Void> freezeAccount(
            @PathVariable Long id,
            @RequestBody FreezeAccountRequest request) {
        accountService.freezeAccount(id, request.getStatus());
        return ResponseEntity.ok().build();
    }

    // ── S2-F5: Filter by Detail Field ─────────────────────────────────────────

    @GetMapping("/details/search")
    public ResponseEntity<List<Account>> filterByDetailField(
            @RequestParam String key,
            @RequestParam String value,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(accountService.filterByDetailField(key, value, status));
    }

    // ── S2-F6: Top Balance Report ─────────────────────────────────────────────

    @GetMapping("/reports/top-balance")
    public ResponseEntity<?> getTopBalanceReport(@RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(accountService.getTopAccounts(limit));
    }

    // ── S2-F7: Rate Account ───────────────────────────────────────────────────

    @PostMapping("/{id}/rate")
    public ResponseEntity<Void> rateAccount(
            @PathVariable Long id,
            @RequestBody RateAccountRequest request) {
        accountService.rateAccount(id, request.getStatementId(), request.getRating());
        return ResponseEntity.ok().build();
    }

    // ── S2-F8: Verify Statement ───────────────────────────────────────────────

    @PutMapping("/{accountId}/statements/{statementId}/verify")
    public ResponseEntity<Account> verifyStatement(
            @PathVariable Long accountId,
            @PathVariable Long statementId,
            @RequestBody VerifyStatementRequest request) {
        return ResponseEntity.ok(accountService.verifyStatement(
                accountId, statementId, request.getVerifiedBy()));
    }

    // ── S2-F9: Expired Statements ─────────────────────────────────────────────

    @GetMapping("/statements/expired")
    public ResponseEntity<List<AccountStatementAlertDTO>> getAccountsWithExpiredStatements() {
        return ResponseEntity.ok(accountService.getAccountsWithExpiredStatements());
    }

    // ── S2-F10: Full-Text Search (Elasticsearch) ──────────────────────────────

    @GetMapping("/search/full-text")
    public ResponseEntity<?> fullTextSearch(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Double minRating,
            @RequestParam(required = false) Double maxRating) {
        try {
            List<AccountDocument> results =
                    accountService.fullTextSearch(query, type, status, minRating, maxRating);
            return ResponseEntity.ok(results);
        } catch (Exception e) {
            return ResponseEntity.status(400).body(e.getMessage());
        }
    }

    // ── S2-F11: Manual Index to Elasticsearch ────────────────────────────────

    @PostMapping("/{id}/index")
    public ResponseEntity<?> indexAccount(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(accountService.indexAccount(id));
        } catch (Exception e) {
            int status = e instanceof org.springframework.web.server.ResponseStatusException rse
                    ? rse.getStatusCode().value()
                    : 500;
            return ResponseEntity.status(status).body(e.getMessage());
        }
    }

    // ── S2-F12: Per-Account Dashboard ────────────────────────────────────────

    @GetMapping("/{id}/dashboard")
    public ResponseEntity<?> getAccountDashboard(@PathVariable Long id, HttpServletRequest request) {
        try {
            return ResponseEntity.ok(accountService.getAccountDashboard(id, request));
        } catch (Exception e) {
            int status = e instanceof org.springframework.web.server.ResponseStatusException rse
                    ? rse.getStatusCode().value()
                    : 500;
            return ResponseEntity.status(status).body(e.getMessage());
        }
    }

    // ── General Dashboard ─────────────────────────────────────────────────────

    @GetMapping("/dashboard")
    public Map<String, Object> getDashboard() {
        return accountService.getDashboard();
    }

    // ── Test Helpers (TC49, TC50) ─────────────────────────────────────────────

    @GetMapping("/internal/tx-stats/{accountId}")
    public Map<String, Object> getRawTransactionStats(@PathVariable Long accountId) {
        return accountService.getRawTransactionStats(accountId);
    }

    @GetMapping("/internal/events/count")
    public Map<String, Object> getEventsCount() {
        return Map.of("count", accountService.getEventsCount());
    }
}
