package com.team33.financetracker.transaction.service;

import com.team33.financetracker.transaction.client.AccountServiceClient;
import com.team33.financetracker.transaction.client.BudgetServiceClient;
import com.team33.financetracker.transaction.client.UserServiceClient;
import com.team33.financetracker.transaction.dto.AccountDTO;
import com.team33.financetracker.transaction.dto.AccountsExistDTO;
import com.team33.financetracker.transaction.config.RabbitMQConfig;
import com.team33.financetracker.transaction.events.TransactionCompletedEvent;
import com.team33.financetracker.transaction.events.TransactionVoidedEvent;
import com.team33.financetracker.transaction.dto.SplitDetailsDTO;
import com.team33.financetracker.transaction.dto.AccountTransactionSummaryDTO;
import com.team33.financetracker.transaction.dto.NetIncomeDTO;
import com.team33.financetracker.transaction.dto.TransactionAnalyticsDTO;
import com.team33.financetracker.transaction.dto.UserTransactionSummaryDTO;
import com.team33.financetracker.transaction.dto.TransactionAnalyticsDashboardDTO;
import com.team33.financetracker.transaction.dto.TransactionDetailsDTO;
import com.team33.financetracker.transaction.dto.TransactionUpdateDTO;
import com.team33.financetracker.transaction.dto.TransferEstimateDTO;
import com.team33.financetracker.transaction.dto.UserDTO;
import com.team33.financetracker.transaction.event.TransactionEvent;
import com.team33.financetracker.transaction.events.TransactionApprovedEvent;
import com.team33.financetracker.transaction.factory.EventType;
import com.team33.financetracker.transaction.factory.TransactionEventFactory;
import com.team33.financetracker.transaction.messaging.RabbitMQEventPublisher;
import com.team33.financetracker.transaction.model.*;
import com.team33.financetracker.transaction.observer.TransactionObserver;
import com.team33.financetracker.transaction.repository.TransactionRepository;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TransactionService {

    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);

    private final TransactionRepository transactionRepository;
    private final List<TransactionObserver> observers;
    private final UserServiceClient userServiceClient;
    private final AccountServiceClient accountServiceClient;
    private final BudgetServiceClient budgetServiceClient;
    private final RabbitMQEventPublisher rabbitMQEventPublisher;

    public TransactionService(TransactionRepository transactionRepository,
                              List<TransactionObserver> observers,
                              UserServiceClient userServiceClient,
                              AccountServiceClient accountServiceClient,
                              BudgetServiceClient budgetServiceClient,
                              RabbitMQEventPublisher rabbitMQEventPublisher) {
        this.transactionRepository = transactionRepository;
        this.observers = observers;
        this.userServiceClient = userServiceClient;
        this.accountServiceClient = accountServiceClient;
        this.budgetServiceClient = budgetServiceClient;
        this.rabbitMQEventPublisher = rabbitMQEventPublisher;
    }

    private void notifyObservers(TransactionEvent event) {
        observers.forEach(o -> o.onEvent(event));
    }

    public void logAnalyticsViewed(LocalDate startDate, LocalDate endDate) {
        Map<String, Object> data = Map.of(
                "startDate", startDate.toString(),
                "endDate", endDate.toString()
        );
        TransactionEvent event = TransactionEventFactory.create(EventType.ANALYTICS_VIEWED, data);
        notifyObservers(event);
    }

    @Cacheable(cacheNames = "transaction-service", key = "'S3-F10::' + #startDate + '-' + #endDate")
    public TransactionAnalyticsDashboardDTO getAnalyticsDashboard(LocalDate startDate, LocalDate endDate) {
        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(23, 59, 59, 999_000_000);

        Object[] row = transactionRepository.aggregateAnalytics(startDateTime, endDateTime);
        Object[] values = (row != null && row.length == 1 && row[0] instanceof Object[])
                ? (Object[]) row[0]
                : row;

        long totalTransactions     = toLong(values[0]);
        long completedTransactions = toLong(values[1]);
        BigDecimal totalIncome     = toBigDecimal(values[3]);
        BigDecimal totalExpenses   = toBigDecimal(values[4]);

        double netFlow = totalIncome.subtract(totalExpenses).doubleValue();
        double completionRate = totalTransactions > 0
                ? (double) completedTransactions / totalTransactions
                : 0.0;

        List<Object[]> categoryRows = transactionRepository.countByCategory(startDateTime, endDateTime);
        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (Object[] r : categoryRows) {
            byCategory.put(r[0].toString(), toLong(r[1]));
        }

        List<Object[]> statusRows = transactionRepository.countByStatus(startDateTime, endDateTime);
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (Object[] r : statusRows) {
            byStatus.put(r[0].toString(), toLong(r[1]));
        }

        return TransactionAnalyticsDashboardDTO.builder()
                .totalTransactions(totalTransactions)
                .totalIncome(totalIncome.doubleValue())
                .totalExpenses(totalExpenses.doubleValue())
                .netFlow(netFlow)
                .completionRate(completionRate)
                .transactionsByCategory(byCategory)
                .transactionsByStatus(byStatus)
                .build();
    }

    public List<Transaction> searchTransactions(TransactionStatus status, LocalDate startDate, LocalDate endDate) {
        return transactionRepository.findByStatusAndDateRange(
                status,
                startDate.atStartOfDay(),
                endDate.atTime(23, 59, 59)
        );
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(cacheNames = "transaction-service", key = "'crud::ById::transaction::' + #transactionId"),
        @CacheEvict(cacheNames = "transaction-service", key = "'S3-F12::' + #transactionId")
    })
    public Transaction approveTransaction(Long transactionId, Long approverId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));

        if (transaction.getStatus() != TransactionStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PENDING transactions can be approved");
        }

        UserDTO approver;
        try {
            approver = userServiceClient.getUser(approverId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Approver not found");
        } catch (FeignException e) {
            log.warn("Feign call to user-service.getUser failed for approver {}: {}", approverId, e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "User service temporarily unavailable");
        }

        if (!"ADMIN".equals(approver.role())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Approver must be ADMIN");
        }

        transaction.setApproverId(approverId);
        transaction.setStatus(TransactionStatus.APPROVED);
        transactionRepository.save(transaction);

        publishWithTransactionMdc(transaction, "transaction.approved", new TransactionApprovedEvent(
                        transaction.getId(),
                        transaction.getAccountId(),
                        transaction.getToAccountId(),
                        transaction.getType().name(),
                        transaction.getAmount(),
                        approverId));

        return transaction;
    }

    public TransferEstimateDTO estimateTransfer(Long accountId, Long toAccountId, Double amount) {
        try {
            AccountsExistDTO existence = accountServiceClient.accountsExist(List.of(accountId, toAccountId));
            if (!Boolean.TRUE.equals(existence.allExist())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found");
            }
        } catch (ResponseStatusException e) {
            throw e;
        } catch (feign.FeignException e) {
            log.warn("Feign call to account-service.accountsExist failed during estimate: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Account service temporarily unavailable");
        }
        if (amount == null || amount <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must be positive");
        }

        Double minAmount = amount * 0.8;
        Double maxAmount = amount * 1.2;
        int similarCount = transactionRepository.countSimilarActiveTransactions(minAmount, maxAmount);

        double feePercentage;
        if (similarCount <= 10) {
            feePercentage = 0.5;
        } else if (similarCount <= 25) {
            feePercentage = 1.0;
        } else {
            feePercentage = 2.0;
        }

        Double transferFee = amount * feePercentage / 100;
        Double netTransfer = amount - transferFee;

        return new TransferEstimateDTO(amount, transferFee, netTransfer, feePercentage);
    }

    // States from which a user-initiated void is permitted (spec §8.4 state diagram).
    // PENDING + APPROVED are direct-user flows; COMPLETING, REPORT_PENDING,
    // REPORT_FAILED are valid mid-saga compensation entry points.
    private static final java.util.EnumSet<TransactionStatus> VOIDABLE_STATES =
            java.util.EnumSet.of(
                    TransactionStatus.PENDING,
                    TransactionStatus.APPROVED,
                    TransactionStatus.COMPLETING,
                    TransactionStatus.REPORT_PENDING,
                    TransactionStatus.REPORT_FAILED);

    @Transactional
    @Caching(evict = {
        @CacheEvict(cacheNames = "transaction-service", key = "'crud::ById::transaction::' + #transactionId"),
        @CacheEvict(cacheNames = "transaction-service", key = "'S3-F12::' + #transactionId")
    })
    public Transaction voidTransaction(Long transactionId, String reason) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));

        TransactionStatus previousStatus = transaction.getStatus();
        if (!VOIDABLE_STATES.contains(previousStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Transaction in status " + previousStatus + " cannot be voided");
        }

        // §8.4: local-only state mutation. Account-balance and budget reversal
        // are owned by S2/S4 consumers of transaction.voided — we no longer
        // touch the accounts table directly.
        transaction.setPreviousStatus(previousStatus);
        transaction.setReason(reason);
        transaction.setStatus(TransactionStatus.VOIDED);
        Transaction saved = transactionRepository.save(transaction);

        publishWithTransactionMdc(saved, "transaction.voided", new TransactionVoidedEvent(
                        saved.getId(),
                        saved.getUserId(),
                        saved.getAccountId(),
                        saved.getToAccountId(),
                        saved.getCategory() != null ? saved.getCategory().name() : null,
                        saved.getType() != null ? saved.getType().name() : null,
                        saved.getAmount(),
                        previousStatus.name(),
                        reason));

        return saved;
    }

    public Transaction createTransaction(Transaction transaction) {
        if (transaction.getStatus() == null) {
            transaction.setStatus(TransactionStatus.PENDING);
        }
        if (transaction.getTransactionDate() == null) {
            transaction.setTransactionDate(LocalDateTime.now());
        }
        if (transaction.getCurrency() == null) {
            transaction.setCurrency("USD");
        }
        if (transaction.getCategory() == null) {
            transaction.setCategory(TransactionCategory.OTHER);
        }
        return transactionRepository.save(transaction);
    }

    @Cacheable(cacheNames = "transaction-service", key = "'S3-F12::' + #transactionId")
    public TransactionDetailsDTO getTransactionDetails(Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));

        long totalSplits = transaction.getSplits().size();
        long settledSplits = transaction.getSplits().stream()
                .filter(s -> s.getStatus() == SplitStatus.SETTLED)
                .count();

        List<SplitDetailsDTO> splitDtos = transaction.getSplits().stream()
                .sorted(java.util.Comparator.comparing(TransactionSplit::getSplitOrder))
                .map(s -> {
                    SplitDetailsDTO splitDto = new SplitDetailsDTO();
                    splitDto.setId(s.getId());
                    splitDto.setSplitOrder(s.getSplitOrder());
                    splitDto.setRecipientName(s.getRecipientName());
                    splitDto.setAmount(s.getAmount());
                    splitDto.setDescription(s.getDescription());
                    splitDto.setStatus(s.getStatus());
                    splitDto.setMetadata(s.getMetadata());
                    return splitDto;
                })
                .collect(java.util.stream.Collectors.toList());

        return TransactionDetailsDTO.builder()
                .transactionId(transaction.getId())
                .accountId(transaction.getAccountId())
                .userId(transaction.getUserId())
                .status(transaction.getStatus())
                .amount(transaction.getAmount())
                .metadata(transaction.getMetadata())
                .totalSplits(totalSplits)
                .settledSplits(settledSplits)
                .splits(splitDtos)
                .build();
    }

    @Cacheable(cacheNames = "transaction-service", key = "'crud::ById::transaction::' + #id")
    public Transaction getTransactionById(Long id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
    }

    public List<Transaction> getAllTransactions() {
        return transactionRepository.findAll();
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(cacheNames = "transaction-service", key = "'crud::ById::transaction::' + #id"),
        @CacheEvict(cacheNames = "transaction-service", key = "'S3-F12::' + #id")
    })
    public Transaction updateTransaction(Long id, TransactionUpdateDTO dto) {
        Transaction transaction = getTransactionById(id);
        if (dto.getAccountId() != null)      transaction.setAccountId(dto.getAccountId());
        if (dto.getToAccountId() != null)    transaction.setToAccountId(dto.getToAccountId());
        if (dto.getUserId() != null)         transaction.setUserId(dto.getUserId());
        if (dto.getApproverId() != null)     transaction.setApproverId(dto.getApproverId());
        if (dto.getAmount() != null)         transaction.setAmount(dto.getAmount());
        if (dto.getType() != null)           transaction.setType(dto.getType());
        if (dto.getCategory() != null)       transaction.setCategory(dto.getCategory());
        if (dto.getCurrency() != null)       transaction.setCurrency(dto.getCurrency());
        if (dto.getDescription() != null)    transaction.setDescription(dto.getDescription());
        if (dto.getStatus() != null)         transaction.setStatus(dto.getStatus());
        if (dto.getMetadata() != null)       transaction.setMetadata(dto.getMetadata());
        if (dto.getTransactionDate() != null) transaction.setTransactionDate(dto.getTransactionDate());
        if (dto.getCompletedAt() != null)    transaction.setCompletedAt(dto.getCompletedAt());
        return transactionRepository.save(transaction);
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(cacheNames = "transaction-service", key = "'crud::ById::transaction::' + #id"),
        @CacheEvict(cacheNames = "transaction-service", key = "'S3-F12::' + #id")
    })
    public void deleteTransaction(Long id) {
        Transaction transaction = getTransactionById(id);
        transactionRepository.delete(transaction);
    }

    public TransactionAnalyticsDTO getAnalytics(LocalDate startDate, LocalDate endDate) {
        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(LocalTime.MAX);

        Object[] row = transactionRepository.aggregateAnalytics(startDateTime, endDateTime);

        Object[] values = (row != null && row.length == 1 && row[0] instanceof Object[])
                ? (Object[]) row[0]
                : row;

        long totalTransactions      = toLong(values[0]);
        long completedTransactions  = toLong(values[1]);
        long voidedTransactions     = toLong(values[2]);
        BigDecimal totalIncome      = toBigDecimal(values[3]);
        BigDecimal totalExpenses    = toBigDecimal(values[4]);

        double savingsRate;
        if (totalIncome.compareTo(BigDecimal.ZERO) > 0) {
            savingsRate = totalIncome.subtract(totalExpenses)
                    .divide(totalIncome, 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .doubleValue();
        } else {
            savingsRate = 0.0;
        }

        return new TransactionAnalyticsDTO(
                totalTransactions,
                completedTransactions,
                voidedTransactions,
                totalIncome,
                totalExpenses,
                savingsRate
        );
    }

    private static long toLong(Object value) {
        if (value == null) return 0L;
        if (value instanceof Number n) return n.longValue();
        return Long.parseLong(value.toString());
    }

    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal bd) return bd;
        if (value instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return new BigDecimal(value.toString());
    }

    public List<Transaction> filterByMetadata(String key, String value) {
        if (key == null || key.isBlank() || value == null || value.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Both 'key' and 'value' query parameters are required");
        }
        return transactionRepository.findByMetadataField(key, value);
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(cacheNames = "transaction-service", key = "'crud::ById::transaction::' + #transactionId"),
        @CacheEvict(cacheNames = "transaction-service", key = "'S3-F12::' + #transactionId")
    })
    public Transaction completeTransaction(Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Transaction not found"));

        if (transaction.getStatus() != TransactionStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only APPROVED transactions can be completed");
        }

        // ── S3-F4 saga pre-checks (spec §8.3) ────────────────────────────────
        // All three Feign calls must pass before publishing transaction.completed.
        // user-service and account-service failures are blocking; a missing
        // ACTIVE budget for this category is acceptable (saga proceeds, S4 no-ops).

        UserDTO user;
        try {
            user = userServiceClient.getUser(transaction.getUserId());
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User not found");
        } catch (FeignException e) {
            log.warn("Feign call to user-service.getUser failed during complete-pre-check for user {}: {}",
                    transaction.getUserId(), e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "User service temporarily unavailable");
        }
        if (!"ACTIVE".equals(user.status())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User is not active");
        }

        AccountDTO account;
        try {
            account = accountServiceClient.getAccount(transaction.getAccountId());
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Account not found");
        } catch (FeignException e) {
            log.warn("Feign call to account-service.getAccount failed during complete-pre-check for account {}: {}",
                    transaction.getAccountId(), e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Account service temporarily unavailable");
        }
        if (!"ACTIVE".equals(account.status())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Account is not active");
        }

        try {
            budgetServiceClient.getActiveBudget(
                    transaction.getUserId(), transaction.getCategory().name());
        } catch (FeignException.NotFound e) {
            log.debug("No active budget for user {} category {} — saga proceeds without budget increment",
                    transaction.getUserId(), transaction.getCategory());
        } catch (FeignException e) {
            log.warn("Feign call to budget-service.getActiveBudget failed during complete-pre-check: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Budget service temporarily unavailable");
        }

        // Pre-checks passed — enter the saga.
        log.info("Saga transitioning transactionId={} from {} to {}",
                transaction.getId(), transaction.getStatus(), TransactionStatus.COMPLETING);
        transaction.setStatus(TransactionStatus.COMPLETING);
        Transaction saved = transactionRepository.save(transaction);

        LocalDateTime completedAt = LocalDateTime.now();
        publishWithTransactionMdc(saved, "transaction.completed", new TransactionCompletedEvent(
                        saved.getId(),
                        saved.getUserId(),
                        saved.getAccountId(),
                        saved.getCategory().name(),
                        saved.getType().name(),
                        saved.getAmount(),
                        completedAt));

        return saved;
    }

    public List<Object[]> getUserDetailsByTransactionId(Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));

        AccountDTO account;
        try {
            account = accountServiceClient.getAccount(transaction.getAccountId());
        } catch (FeignException.NotFound e) {
            return List.of();
        } catch (FeignException e) {
            log.warn("Feign call to account-service.getAccount failed while loading transaction owner: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Account service temporarily unavailable");
        }

        Long ownerId = account.userId() != null ? account.userId() : transaction.getUserId();
        if (ownerId == null) {
            return List.of();
        }

        UserDTO user;
        try {
            user = userServiceClient.getUser(ownerId);
        } catch (FeignException.NotFound e) {
            return List.of();
        } catch (FeignException e) {
            log.warn("Feign call to user-service.getUser failed while loading transaction owner: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "User service temporarily unavailable");
        }

        return List.<Object[]>of(new Object[] { user.id(), user.name(), "" });
    }

    public UserTransactionSummaryDTO getUserTransactionSummary(Long userId) {
        Object[] row = transactionRepository.getUserTransactionSummary(userId);
        Object[] values = (row != null && row.length == 1 && row[0] instanceof Object[])
                ? (Object[]) row[0] : row;
        return new UserTransactionSummaryDTO(
                toLong(values[0]),
                toLong(values[1]),
                toLong(values[2]),
                toBigDecimal(values[3]).doubleValue(),
                toBigDecimal(values[4]).doubleValue()
        );
    }

    public NetIncomeDTO getNetIncome(Long userId, LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(23, 59, 59, 999_000_000);
        Object[] row = transactionRepository.getNetIncome(userId, start, end);
        Object[] values = (row != null && row.length == 1 && row[0] instanceof Object[])
                ? (Object[]) row[0] : row;
        return new NetIncomeDTO(
                toBigDecimal(values[0]).doubleValue(),
                toLong(values[1])
        );
    }

    public long getCompletedTransactionCount(Long userId) {
        return transactionRepository.countCompletedByUserId(userId);
    }

    public AccountTransactionSummaryDTO getAccountTransactionSummary(Long accountId,
                                                                      LocalDate startDate,
                                                                      LocalDate endDate) {
        LocalDateTime start = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime end = endDate != null ? endDate.atTime(23, 59, 59, 999_000_000) : null;
        Object[] row = transactionRepository.getAccountTransactionSummary(accountId, start, end);
        Object[] values = (row != null && row.length == 1 && row[0] instanceof Object[])
                ? (Object[]) row[0] : row;
        double deposits = toBigDecimal(values[0]).doubleValue();
        double withdrawals = toBigDecimal(values[1]).doubleValue();
        return new AccountTransactionSummaryDTO(deposits, withdrawals, deposits - withdrawals, toLong(values[2]));
    }

    public int getPendingTransactionCount(Long accountId) {
        return transactionRepository.countPendingByAccountId(accountId);
    }

    private void publishWithTransactionMdc(Transaction transaction, String routingKey, Object event) {
        try {
            MDC.put("transactionId", String.valueOf(transaction.getId()));
            MDC.put("userId", String.valueOf(transaction.getUserId()));
            MDC.put("accountId", String.valueOf(transaction.getAccountId()));
            rabbitMQEventPublisher.publish(RabbitMQConfig.TRANSACTION_EVENTS_EXCHANGE, routingKey, event);
        } finally {
            MDC.remove("transactionId");
            MDC.remove("userId");
            MDC.remove("accountId");
        }
    }
}
