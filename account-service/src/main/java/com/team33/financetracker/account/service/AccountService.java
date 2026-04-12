package com.team33.financetracker.account.service;

import com.team33.financetracker.account.dto.AccountStatementAlertDTO;
import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatement;
import com.team33.financetracker.account.dto.AccountSummaryDTO;
import com.team33.financetracker.account.dto.TopAccountDTO;
import com.team33.financetracker.account.model.AccountStatus;
import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatement;
import com.team33.financetracker.account.model.AccountStatus;
import com.team33.financetracker.account.repository.AccountRepository;
import com.team33.financetracker.account.repository.AccountStatementRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;

@Service
public class AccountService {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private AccountStatementRepository accountStatementRepository;

    // CREATE
    public Account createAccount(Account account) {
        return accountRepository.save(account);
    }

    // READ ALL
    public List<Account> getAllAccounts() {
        return accountRepository.findAll();
    }

    // READ ONE
    public Account getAccountById(Long id) {
        return accountRepository.findById(id).orElse(null);
    }

    // DELETE
    // Feature 1: Search
    public List<Account> searchAccounts(AccountStatus status, Double min, Double max) {
        return accountRepository.findByStatusAndBalanceBetweenOrderByBalanceDesc(status, min, max);
    }

    // Feature 2: Top Report
    // Feature 2: Top Balance Report
    public List<TopAccountDTO> getTopAccounts(int limit) {
        return accountRepository.findTopBalanceAccounts(limit).stream()
                .map(row -> new TopAccountDTO(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        (Double) row[2]
                )).toList();
    }

    // 1. CREATE
    public Account createAccount(Account account) {
        return accountRepository.save(account);
    }

    // Baseline CRUD
    public Account createAccount(Account account) { return accountRepository.save(account); }
    public List<Account> getAllAccounts() { return accountRepository.findAll(); }
    public Account getAccountById(Long id) { return accountRepository.findById(id).orElse(null); }
    public void deleteAccount(Long id) { accountRepository.deleteById(id); }
    // 4. DELETE
    public void deleteAccount(Long id) {
        accountRepository.deleteById(id);
    }

    // S2-F9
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
    // S2-F8
    @Transactional
    public Account verifyStatement(Long accountId, Long statementId, Long verifiedBy) {

        // 1. Find account
    // S2-F7
    @Transactional
    public void rateAccount(Long accountId, Long statementId, Integer rating) {
    // S2-F4
    @Transactional
    public void freezeAccount(Long accountId, String requestedStatus) {
    // S2-F5
    public List<Account> filterByDetailField(String key, String value, String status) {
        return accountRepository.findByDetailField(key, value, status);
    }
    // S2-F3
    public AccountSummaryDTO getTransactionSummary(Long accountId, LocalDate startDate, LocalDate endDate) {
    // READ ALL
    public List<Account> getAllAccounts() {
        return accountRepository.findAll();
    }

    // READ ONE
    public Account getAccountById(Long id) {
        return accountRepository.findById(id).orElse(null);
    }

    // DELETE
    public void deleteAccount(Long id) {
        accountRepository.deleteById(id);
    }

    // S2-F7
    @Transactional
    public void rateAccount(Long accountId, Long statementId, Integer rating) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found with id: " + accountId));

        // 2. Find statement
        if (rating < 1 || rating > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Rating must be between 1 and 5");
        }

        AccountStatement statement = accountStatementRepository.findById(statementId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Statement not found with id: " + statementId));

        // 3. Verify statement belongs to this account
        if (!statement.getAccount().getId().equals(accountId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Statement does not belong to this account");
        }

        // 4. Check statement is not expired
        if (statement.getExpiryDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Statement is expired");
        }

        // 5. Check verifiedBy user exists
        Long userCount = accountRepository.countUsersById(verifiedBy);
        if (userCount == null || userCount == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "User not found with id: " + verifiedBy);
        }

        // 6. Check verifiedBy user is ADMIN
        Long adminCount = accountRepository.countAdminUsers(verifiedBy);
        if (adminCount == null || adminCount == 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "User is not an ADMIN");
        }

        // 7. Set verified = true
        statement.setVerified(true);

        // 8. Update metadata
        Map<String, Object> metadata = statement.getMetadata();
        if (metadata == null) {
            metadata = new HashMap<>();
        }
        metadata.put("verifiedAt", LocalDateTime.now().toString());
        metadata.put("verifiedBy", verifiedBy);
        statement.setMetadata(metadata);

        // 9. Save statement
        accountStatementRepository.save(statement);

        // 10. Return updated account
        return accountRepository.findById(accountId).get();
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
        Object[] row = accountRepository.getTransactionSummary(accountId, startDate, endDate);

        double totalDeposits    = row[0] != null ? ((Number) row[0]).doubleValue() : 0.0;
        double totalWithdrawals = row[1] != null ? ((Number) row[1]).doubleValue() : 0.0;
        long transactionCount   = row[2] != null ? ((Number) row[2]).longValue()   : 0L;
        double netChange        = totalDeposits - totalWithdrawals;

        return new AccountSummaryDTO(
                account.getId(),
                account.getName(),
                totalDeposits,
                totalWithdrawals,
                netChange,
                transactionCount
        );
    }
    public List<Account> searchAccounts(AccountStatus status, Double min, Double max) {
        if (min > max) {
            throw new IllegalArgumentException("Min balance cannot be greater than max balance");
        }
        return accountRepository.findByStatusAndBalanceBetweenOrderByBalanceDesc(status, min, max);
    }

}