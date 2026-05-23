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
        indexAccount(saved);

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

    @CacheEvict(value = "accounts", key = "#id")
    public Account updateAccount(Long id, Account changes) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found with id: " + id));
        if (changes.getUserId() != null) account.setUserId(changes.getUserId());
        if (changes.getName() != null) account.setName(changes.getName());
        if (changes.getType() != null) account.setType(changes.getType());
        if (changes.getCurrency() != null) account.setCurrency(changes.getCurrency());
        if (changes.getBalance() != null) account.setBalance(changes.getBalance());
        if (changes.getStatus() != null) account.setStatus(changes.getStatus());
        if (changes.getRating() != null) account.setRating(changes.getRating());
        if (changes.getTotalRatings() != null) account.setTotalRatings(changes.getTotalRatings());
        if (changes.getAccountDetails() != null) account.setAccountDetails(changes.getAccountDetails());
        Account saved = accountRepository.save(account);
        indexAccount(saved);
        notifyObservers("UPDATE", id);
        return saved;
    }

    private void indexAccount(Account account) {
        try {
            String elasticUrl = System.getenv().getOrDefault("SPRING_ELASTICSEARCH_URIS",
                    System.getenv().getOrDefault("ELASTICSEARCH_URL", "http://elasticsearch:9200"));
            if (elasticUrl.contains(",")) {
                elasticUrl = elasticUrl.substring(0, elasticUrl.indexOf(','));
            }
            String documentJson = String.format(java.util.Locale.ROOT,
                    "{\"id\":%d,\"name\":\"%s\",\"type\":\"%s\",\"status\":\"%s\",\"balance\":%s,\"rating\":%s}",
                    account.getId(),
                    escapeJson(account.getName()),
                    account.getType(),
                    account.getStatus(),
                    account.getBalance(),
                    account.getRating());
            java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create(elasticUrl + "/accounts/_doc/" + account.getId() + "?refresh=true"))
                    .header("Content-Type", "application/json")
                    .PUT(java.net.http.HttpRequest.BodyPublishers.ofString(documentJson))
                    .build();
            java.net.http.HttpClient.newHttpClient().send(request, java.net.http.HttpResponse.BodyHandlers.discarding());
        } catch (Exception ignored) {
        }
    }

    private String escapeJson(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    // S2-F1: Search Accounts
    public List<Account> searchAccounts(AccountStatus status, String type, Double min, Double max,
                                        Double minRating, Double maxRating) {
        if (min != null && max != null && min > max) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Min balance cannot be greater than max balance");
        }
        if (minRating != null && maxRating != null && minRating > maxRating) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Min rating cannot be greater than max rating");
        }
        return accountRepository.searchAccountsAdvanced(
                status == null ? null : status.name(),
                type,
                min,
                max,
                minRating,
                maxRating
        );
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

        Object[] raw = accountRepository.getTransactionSummary(accountId, startDate, endDate);
        Object[] row = (raw != null && raw.length == 1 && raw[0] instanceof Object[])
                ? (Object[]) raw[0]
                : raw;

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
                        row[2] == null ? 0.0 : ((Number) row[2]).doubleValue()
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
                List<Map<String, Object>> statementViews = expiredStatements.stream()
                        .map(statement -> {
                            Map<String, Object> view = new LinkedHashMap<>();
                            view.put("id", statement.getId());
                            view.put("statementType", statement.getType());
                            view.put("type", statement.getType());
                            view.put("documentUrl", statement.getDocumentUrl());
                            view.put("expiryDate", statement.getExpiryDate());
                            view.put("verified", statement.getVerified());
                            view.put("uploadedAt", statement.getUploadedAt());
                            view.put("metadata", statement.getMetadata());
                            return view;
                        })
                        .collect(Collectors.toList());
                result.add(new AccountStatementAlertDTO(
                        account.getId(),
                        account.getName(),
                        account.getStatus().toString(),
                        statementViews,
                        statementViews.size()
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
    public Account getAccountByIdOrThrow(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found with id: " + id));
    }

    public Map<String, Object> getDashboard(Long accountId) {
        Map<String, Object> data = new HashMap<>();

        if (accountId != null) {
            Account account = getAccountByIdOrThrow(accountId);
            data.put("accountId", account.getId());
            data.put("name", account.getName());
            data.put("balance", account.getBalance());
            data.put("status", account.getStatus());

            Object[] raw = accountRepository.getDashboardTransactionSummary(accountId);
            Object[] row = (raw != null && raw.length == 1 && raw[0] instanceof Object[])
                    ? (Object[]) raw[0]
                    : raw;
            long totalTransactions = row != null && row.length > 0 && row[0] != null
                    ? ((Number) row[0]).longValue()
                    : 0L;
            double totalDeposits = row != null && row.length > 1 && row[1] != null
                    ? ((Number) row[1]).doubleValue()
                    : 0.0;
            double totalWithdrawals = row != null && row.length > 2 && row[2] != null
                    ? ((Number) row[2]).doubleValue()
                    : 0.0;
            data.put("totalTransactions", totalTransactions);
            data.put("totalOrders", totalTransactions);
            data.put("totalRevenue", totalDeposits);
            data.put("totalDeposits", totalDeposits);
            data.put("totalWithdrawals", totalWithdrawals);
            data.put("netChange", totalDeposits - totalWithdrawals);
        }
        data.put("totalAccounts", accountRepository.count());
        data.put("activeAccounts", accountRepository.countByStatus(AccountStatus.ACTIVE));
        notifyObservers("DASHBOARD", accountId);

        return data;
    }


}
