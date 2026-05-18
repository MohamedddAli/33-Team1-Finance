package com.team33.financetracker.account.service;
import com.team33.financetracker.account.messaging.AccountEventPublisher;
import com.team33.financetracker.account.exception.RemoteResourceNotFoundException;
import feign.FeignException;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import com.team33.financetracker.account.client.TransactionServiceClient;
import com.team33.financetracker.account.client.dto.AccountTransactionSummaryDTO;
import com.team33.financetracker.account.dto.AccountBalanceSummaryDTO;
import com.team33.financetracker.account.dto.AccountDashboardDTO;
import com.team33.financetracker.account.dto.AccountStatementAlertDTO;
import com.team33.financetracker.account.dto.AccountSummaryDTO;
import com.team33.financetracker.account.dto.AccountsExistDTO;
import com.team33.financetracker.account.dto.OwnerDTO;
import com.team33.financetracker.account.dto.TopAccountDTO;
import com.team33.financetracker.account.exception.RemoteResourceNotFoundException;
import feign.FeignException;
import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.patterns.singleton.JwtConfigurationManager;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import com.team33.financetracker.account.model.AccountDocument;
import com.team33.financetracker.account.model.AccountStatement;
import com.team33.financetracker.account.model.AccountStatus;
import com.team33.financetracker.account.repository.AccountEventRepository;
import com.team33.financetracker.account.repository.AccountRepository;
import com.team33.financetracker.account.repository.AccountSearchRepository;
import com.team33.financetracker.account.repository.AccountStatementRepository;
import com.team33.financetracker.account.model.AccountEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.team33.financetracker.account.patterns.observer.AccountObserver;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import com.team33.financetracker.account.client.UserServiceClient;
import com.team33.financetracker.account.client.dto.UserDTO;


@Service
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);
    @Autowired
    private AccountEventPublisher accountEventPublisher;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private AccountStatementRepository accountStatementRepository;

    @Autowired
    private AccountSearchRepository accountSearchRepository;

    @Autowired
    private ElasticsearchOperations elasticsearchOperations;

    @Autowired
    private AccountEventRepository accountEventRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private List<AccountObserver> observers;

    private final TransactionServiceClient transactionServiceClient;
    private final UserServiceClient userServiceClient;


    @Autowired
    public AccountService(TransactionServiceClient transactionServiceClient,UserServiceClient userServiceClient) {
        this.transactionServiceClient = transactionServiceClient;
        this.userServiceClient = userServiceClient;
    }

    private void notifyObservers(String action, Long id) {
        for (AccountObserver observer : observers) {
            observer.update(action, id);
        }
    }

    // CREATE
    @CacheEvict(value = "accounts", allEntries = true)
    public Account createAccount(Account account) {
        Account saved = accountRepository.save(account);
        notifyObservers("CREATE", saved.getId());
        accountSearchRepository.save(toDocument(saved));
        return saved;
    }

    // READ ALL
    @Cacheable(value = "accounts")
    public List<Account> getAllAccounts() {
        return accountRepository.findAll();
    }

    // READ ONE
    @Cacheable(value = "accounts", key = "#id")
    public Account getAccountById(Long id) {
        return accountRepository.findById(id).orElse(null);
    }

    // DELETE
    @CacheEvict(value = "accounts", key = "#id")
    public void deleteAccount(Long id) {
        accountRepository.deleteById(id);
        accountSearchRepository.deleteById(id.toString());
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
                        HttpStatus.NOT_FOUND, "Account not found with id: " + id));

        Map<String, Object> existing = account.getAccountDetails();
        if (existing == null) existing = new HashMap<>();
        existing.putAll(newDetails);
        account.setAccountDetails(existing);

        Account updated = accountRepository.save(account);
        notifyObservers("UPDATE", id);
        accountSearchRepository.save(toDocument(updated));
        return updated;
    }

    // S2-F3 lookup: owner
    public OwnerDTO getAccountOwner(Long id) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found with id: " + id));
        return new OwnerDTO(account.getUserId());
    }

    // S2-F3 lookup: exists
    public AccountsExistDTO accountsExist(List<Long> ids) {
        List<Account> found = accountRepository.findAllById(ids);
        return new AccountsExistDTO(found.size() == ids.size());
    }

    // S2-F3 lookup: balance summary
    public AccountBalanceSummaryDTO getBalanceSummary(Long userId) {
        List<Account> active = accountRepository.findActiveAccountsByUserId(userId);
        long count = active.size();
        double total = active.stream()
                .mapToDouble(a -> a.getBalance() != null ? a.getBalance() : 0.0)
                .sum();
        Map<String, Double> breakdown = active.stream()
                .collect(Collectors.groupingBy(
                        Account::getCurrency,
                        Collectors.summingDouble(a -> a.getBalance() != null ? a.getBalance() : 0.0)
                ));
        return new AccountBalanceSummaryDTO(count, total, breakdown);
    }

    // S2-F3: Transaction Summary
    public AccountSummaryDTO getTransactionSummary(Long accountId, String startDate, String endDate) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found with id: " + accountId));

        if (startDate == null || endDate == null) {
            return new AccountSummaryDTO(account.getId(), account.getName(), 0.0, 0.0, 0.0, 0L);
        }

        // RemoteResourceNotFoundException caught here so the controller stays Pattern A (no try-catch)
        try {
            AccountTransactionSummaryDTO remote =
                    transactionServiceClient.getAccountTransactionSummary(accountId, startDate, endDate);
            return new AccountSummaryDTO(account.getId(), account.getName(),
                    remote.getTotalDeposits(), remote.getTotalWithdrawals(),
                    remote.getNetChange(), remote.getTransactionCount());
        } catch (RemoteResourceNotFoundException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Transaction data not found for account: " + accountId);
        } catch (FeignException.Unauthorized e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Authentication failed when calling transaction-service", e);
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "transaction-service error: " + e.status() + " " + e.getMessage(), e);
        }
    }

    // S2-F4: Freeze Account
    @Transactional
    @CacheEvict(value = "accounts", key = "#accountId")
    public void freezeAccount(Long accountId, String requestedStatus) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found with id: " + accountId));

        if ("FROZEN".equalsIgnoreCase(requestedStatus)) {
            int pendingCount;
            try {
                pendingCount = transactionServiceClient.getPendingTransactionCount(accountId);
            } catch (RemoteResourceNotFoundException e) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found in transaction-service: " + accountId);
            } catch (FeignException.Unauthorized e) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Authentication failed when calling transaction-service", e);
            } catch (FeignException e) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "transaction-service error: " + e.status() + " " + e.getMessage(), e);
            }

            if (pendingCount > 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Account has pending transactions");
            }
        }

        String oldStatus = account.getStatus().name();
        String newStatus = requestedStatus.toUpperCase();

        account.setStatus(AccountStatus.valueOf(newStatus));
        accountRepository.save(account);

        accountEventPublisher.publishStatusChanged(
                account.getId(),
                account.getUserId(),
                oldStatus,
                newStatus);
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

        accountEventPublisher.publishAccountRated(
                account.getId(),
                statementId,
                newRating);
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
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Statement is expired");
        }

        UserDTO verifier;
        try {
            verifier = userServiceClient.getUser(verifiedBy);
        } catch (RemoteResourceNotFoundException e) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "verifier not found");
        } catch (FeignException.Unauthorized e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Authentication failed when calling user-service", e);
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "user-service error: " + e.status() + " " + e.getMessage(), e);
        }

        if (!"ADMIN".equals(verifier.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "verifier must be ADMIN");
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
                        account.getId(), account.getName(), account.getStatus().toString(),
                        expiredStatements, expiredStatements.size()));
            }
        }
        return result;
    }

    // S2-F10: Full-Text Search (Elasticsearch)
    public List<AccountDocument> fullTextSearch(String query, String type, String status,
                                                Double minRating, Double maxRating) {
        if (minRating != null && maxRating != null && minRating > maxRating) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "minRating cannot be greater than maxRating");
        }

        List<Query> must = new ArrayList<>();
        List<Query> filters = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            must.add(Query.of(q -> q.multiMatch(m -> m
                    .fields("name^3", "description")
                    .query(query)
            )));
        } else {
            must.add(Query.of(q -> q.matchAll(m -> m)));
        }

        if (type != null && !type.isBlank()) {
            filters.add(Query.of(q -> q.term(t -> t.field("type").value(type))));
        }

        if (status != null && !status.isBlank()) {
            filters.add(Query.of(q -> q.term(t -> t.field("status").value(status))));
        }

        if (minRating != null || maxRating != null) {
            final Double min = minRating;
            final Double max = maxRating;
            filters.add(Query.of(q -> q.range(r -> r.untyped(u -> {
                u.field("rating");
                if (min != null) u.gte(co.elastic.clients.json.JsonData.of(min));
                if (max != null) u.lte(co.elastic.clients.json.JsonData.of(max));
                return u;
            }))));
        }

        NativeQuery nativeQuery = NativeQuery.builder()
                .withQuery(q -> q.bool(b -> b.must(must).filter(filters)))
                .build();

        SearchHits<AccountDocument> hits =
                elasticsearchOperations.search(nativeQuery, AccountDocument.class);

        return hits.getSearchHits().stream()
                .map(hit -> hit.getContent())
                .collect(Collectors.toList());
    }

    // S2-F11: Manual Index
    public AccountDocument indexAccount(Long id) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found with id: " + id));
        return accountSearchRepository.save(toDocument(account));
    }

    // S2-F12: Per-Account Dashboard
    public AccountDashboardDTO getAccountDashboard(Long id, HttpServletRequest request) {
        long startMs = System.currentTimeMillis();
        try (var accountScope = com.team33.financetracker.account.observability.MdcScope.put("accountId", id)) {
            return getAccountDashboardInternal(id, request, startMs);
        }
    }

    private AccountDashboardDTO getAccountDashboardInternal(Long id, HttpServletRequest request, long startMs) {
        // Step A: verify account exists locally
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found with id: " + id));

        // Step B: JWT ownership check (owner OR admin)
        assertCanViewDashboard(account, request);

        // Step C: Feign — null dates = all-time aggregation
        AccountTransactionSummaryDTO txSummary;
        try {
            txSummary = transactionServiceClient.getAccountTransactionSummary(id, null, null);
            } catch (RemoteResourceNotFoundException e) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Transaction data not found for account: " + id);
            } catch (FeignException.Unauthorized e) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "Authentication failed when calling transaction-service", e);
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
            "transaction-service error: " + e.status() + " " + e.getMessage(), e);
        }

        // Step D: local statement count
        long statementsCount = accountStatementRepository.countByAccountId(id);

        // Step E: audit log
        accountEventRepository.save(new AccountEvent("DASHBOARD_VIEWED", id));

        // Step F: build response
        AccountDashboardDTO dashboard = new AccountDashboardDTO(
                txSummary.getTransactionCount(),
                txSummary.getTotalDeposits(),
                txSummary.getTotalWithdrawals(),
                txSummary.getNetChange(),
                statementsCount);
        long elapsedMs = System.currentTimeMillis() - startMs;
        if (elapsedMs > 1000) {
            log.warn("Slow account-dashboard took {}ms", elapsedMs);
        }
        return dashboard;
    }

    private void assertCanViewDashboard(Account account, HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        String token = (authHeader != null && authHeader.startsWith("Bearer "))
                ? authHeader.substring(7) : null;
        if (token == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Not authorized to view this dashboard");
        }
        try {
            String secret = JwtConfigurationManager.getInstance().getSecret();
            byte[] keyBytes;
            try {
                keyBytes = Decoders.BASE64.decode(secret);
            } catch (IllegalArgumentException e) {
                keyBytes = secret.getBytes(StandardCharsets.UTF_8);
            }
            SecretKey key = Keys.hmacShaKeyFor(keyBytes);
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            Object uidObj = claims.get("uid");
            Long uid = uidObj instanceof Number ? ((Number) uidObj).longValue() : null;
            String role = (String) claims.get("role");
            if (!account.getUserId().equals(uid) && !"ADMIN".equals(role)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Not authorized to view this dashboard");
            }
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Not authorized to view this dashboard");
        }
    }

    // General dashboard (kept for backwards compatibility)
    public Map<String, Object> getDashboard() {
        Map<String, Object> data = new HashMap<>();
        data.put("totalAccounts", accountRepository.count());
        data.put("activeAccounts", accountRepository.countByStatus("ACTIVE"));
        return data;
    }

    public List<Account> searchAccounts(String keyword) {
        if (keyword == null || keyword.isEmpty()) return List.of();
        return accountRepository.searchAccounts(keyword);
    }

    // TC49 helper: independent JdbcTemplate query for cross-checking dashboard aggregates
    public Map<String, Object> getRawTransactionStats(Long accountId) {
        String sql = "SELECT COUNT(*) AS cnt, COALESCE(SUM(amount), 0.0) AS total FROM transactions WHERE account_id = ?";
        Map<String, Object> row = jdbcTemplate.queryForMap(sql, accountId);
        return Map.of(
            "count",       ((Number) row.get("cnt")).longValue(),
            "totalAmount", ((Number) row.get("total")).doubleValue()
        );
    }

    // TC50 helper: MongoDB account_events document count
    public long getEventsCount() {
        return accountEventRepository.count();
    }

    private AccountDocument toDocument(Account account) {
        AccountDocument doc = new AccountDocument();
        doc.setId(account.getId().toString());
        doc.setName(account.getName());
        doc.setType(account.getType().name());
        doc.setStatus(account.getStatus().name());
        doc.setRating(account.getRating());
        doc.setBalance(account.getBalance());
        doc.setCurrency(account.getCurrency());

        if (account.getAccountDetails() != null) {
            Object desc = account.getAccountDetails().get("description");
            if (desc != null) doc.setDescription(desc.toString());
        }
        return doc;
    }
}
