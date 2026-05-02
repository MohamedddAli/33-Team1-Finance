package com.team33.financetracker.account.service;

import com.team33.financetracker.account.dto.AccountStatementAlertDTO;
import com.team33.financetracker.account.dto.AccountSummaryDTO;
import com.team33.financetracker.account.dto.TopAccountDTO;
import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatement;
import com.team33.financetracker.account.model.AccountStatus;
import com.team33.financetracker.account.repository.AccountRepository;
import com.team33.financetracker.account.repository.AccountStatementRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.team33.financetracker.account.patterns.observer.AccountObserver;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AccountService {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private AccountStatementRepository accountStatementRepository;

    @Autowired
    private List<AccountObserver> observers;

    private void notifyObservers(String action, Long id) {
        for (AccountObserver observer : observers) {
            observer.update(action, id);
        }
    }
    // CREATE
    @CacheEvict(value = "accounts", allEntries = true)
    public Account createAccount(Account account) {
        Account saved = accountRepository.save(account);

        notifyObservers("CREATE", saved.getId());   // ✅ ADD THIS ONLY

        return saved;
    }
    // READ ALL
    @Cacheable(value = "accounts")
    public List<Account> getAllAccounts() {
        return accountRepository.findAll();
    }

    // READ ONE (MOST IMPORTANT CACHE)
    @Cacheable(value = "accounts", key = "#id")
    public Account getAccountById(Long id) {
        return accountRepository.findById(id).orElse(null);
    }

    // DELETE
    @CacheEvict(value = "accounts", key = "#id")
    public void deleteAccount(Long id) {
        accountRepository.deleteById(id);

        notifyObservers("DELETE", id);
    }

    // S2-F1: Search Accounts
    public List<Account> searchAccounts(AccountStatus status, Double min, Double max) {
        if (min != null && max != null && min > max) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Min balance cannot be greater than max balance");
        }
        return accountRepository.findByStatusAndBalanceBetweenOrderByBalanceDesc(status, min, max);
    }

    // S2-F2: Update Account Details
    @CacheEvict(value = "accounts", key = "#id")
    public Account updateAccountDetails(Long id, Map<String, Object> newDetails) {

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found with id: " + id
                ));

        Map<String, Object> existing = account.getAccountDetails();
        if (existing == null) {
            existing = new HashMap<>();
        }

        existing.putAll(newDetails);
        account.setAccountDetails(existing);

        Account updated = accountRepository.save(account);

        // 🔥 OBSERVER TRIGGER
        notifyObservers("UPDATE", id);

        return updated;
    }
    // S2-F3: Transaction Summary
    public AccountSummaryDTO getTransactionSummary(Long accountId, LocalDate startDate, LocalDate endDate) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found with id: " + accountId));

        Object[] row = accountRepository.getTransactionSummary(accountId, startDate, endDate);

        double totalDeposits    = row[0] != null ? ((Number) row[0]).doubleValue() : 0.0;
        double totalWithdrawals = row[1] != null ? ((Number) row[1]).doubleValue() : 0.0;
        long transactionCount   = row[2] != null ? ((Number) row[2]).longValue()   : 0L;

        double netChange = totalDeposits - totalWithdrawals;

        return new AccountSummaryDTO(account.getId(), account.getName(),
                totalDeposits, totalWithdrawals, netChange, transactionCount);
    }

    // S2-F4: Freeze Account
    @Transactional
    @CacheEvict(value = "accounts", key = "#accountId")
    public void freezeAccount(Long accountId, String requestedStatus) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found with id: " + accountId));

        if ("FROZEN".equalsIgnoreCase(requestedStatus)) {
            Long pendingCount = accountRepository.countPendingTransactions(accountId);
            if (pendingCount != null && pendingCount > 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Cannot freeze account: there are " + pendingCount + " pending transaction(s).");
            }
        }

        account.setStatus(AccountStatus.valueOf(requestedStatus.toUpperCase()));
        accountRepository.save(account);
    }

    // S2-F5: Filter by Detail Field
    public List<Account> filterByDetailField(String key, String value, String status) {
        return accountRepository.findByDetailField(key, value, status);
    }

    // S2-F6: Top Balance Accounts
    public List<TopAccountDTO> getTopAccounts(int limit) {
        return accountRepository.findTopBalanceAccounts(limit).stream()
                .map(row -> new TopAccountDTO(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        (Double) row[2]
                )).toList();
    }

    // S2-F7: Rate Account
    @Transactional
    @CacheEvict(value = "accounts", key = "#accountId")
    public void rateAccount(Long accountId, Long statementId, Integer rating) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found with id: " + accountId));

        if (rating < 1 || rating > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Rating must be between 1 and 5");
        }

        AccountStatement statement = accountStatementRepository.findById(statementId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Statement not found with id: " + statementId));

        if (!statement.getAccount().getId().equals(accountId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Statement does not belong to this account");
        }

        if (!statement.getVerified()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Statement is not verified");
        }

        double currentRating = account.getRating() != null ? account.getRating() : 0.0;
        int totalRatings = account.getTotalRatings() != null ? account.getTotalRatings() : 0;

        double newRating = ((currentRating * totalRatings) + rating) / (totalRatings + 1);

        account.setRating(newRating);
        account.setTotalRatings(totalRatings + 1);

        accountRepository.save(account);
    }

    // S2-F8: Verify Statement
    @Transactional
    @CacheEvict(value = "accounts", key = "#accountId")
    public Account verifyStatement(Long accountId, Long statementId, Long verifiedBy) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found with id: " + accountId));

        AccountStatement statement = accountStatementRepository.findById(statementId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Statement not found with id: " + statementId));

        if (!statement.getAccount().getId().equals(accountId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Statement does not belong to this account");
        }

        if (statement.getExpiryDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Statement is expired");
        }

        Long userCount = accountRepository.countUsersById(verifiedBy);
        if (userCount == null || userCount == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "User not found with id: " + verifiedBy);
        }

        Long adminCount = accountRepository.countAdminUsers(verifiedBy);
        if (adminCount == null || adminCount == 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "User is not an ADMIN");
        }

        statement.setVerified(true);

        Map<String, Object> metadata = statement.getMetadata();
        if (metadata == null) metadata = new HashMap<>();

        metadata.put("verifiedAt", LocalDateTime.now().toString());
        metadata.put("verifiedBy", verifiedBy);

        statement.setMetadata(metadata);

        accountStatementRepository.save(statement);

        return accountRepository.findById(accountId).get();
    }

    // S2-F9: Expired Statements
    public List<AccountStatementAlertDTO> getAccountsWithExpiredStatements() {
        List<Account> accounts = accountRepository.findAccountsWithExpiredStatements();

        List<AccountStatementAlertDTO> result = new ArrayList<>();

        for (Account account : accounts) {
            List<AccountStatement> expiredStatements = account.getAccountStatements()
                    .stream()
                    .filter(s -> s.getExpiryDate() != null &&
                            s.getExpiryDate().isBefore(LocalDate.now()))
                    .collect(Collectors.toList());

            if (!expiredStatements.isEmpty()) {
                result.add(new AccountStatementAlertDTO(
                        account.getId(),
                        account.getName(),
                        account.getStatus().toString(),
                        expiredStatements,
                        expiredStatements.size()
                ));
            }
        }

        return result;
    }

    public List<Account> searchAccounts(String keyword) {
        if (keyword == null || keyword.isEmpty()) {
            return List.of();
        }
        return accountRepository.searchAccounts(keyword);
    }
    public Map<String, Object> getDashboard() {
        Map<String, Object> data = new HashMap<>();

        data.put("totalAccounts", accountRepository.count());
        data.put("activeAccounts", accountRepository.countByStatus("ACTIVE"));

        return data;
    }


}