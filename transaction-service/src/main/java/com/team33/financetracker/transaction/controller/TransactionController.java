package com.team33.financetracker.transaction.controller;

import com.team33.financetracker.transaction.dto.AccountTransactionSummaryDTO;
import com.team33.financetracker.transaction.dto.NetIncomeDTO;
import com.team33.financetracker.transaction.dto.TransactionAnalyticsDTO;
import com.team33.financetracker.transaction.dto.UserTransactionSummaryDTO;
import com.team33.financetracker.transaction.dto.TransactionAnalyticsDashboardDTO;
import com.team33.financetracker.transaction.dto.TransactionDetailsDTO;
import com.team33.financetracker.transaction.dto.TransactionUpdateDTO;
import com.team33.financetracker.transaction.dto.TransferEstimateDTO;
import com.team33.financetracker.transaction.dto.TransferEstimateRequest;
import com.team33.financetracker.transaction.dto.VoidTransactionRequest;
import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionStatus;
import com.team33.financetracker.transaction.model.TransactionType;
import com.team33.financetracker.transaction.observer.TransactionEventPublisher;
import com.team33.financetracker.transaction.service.TransactionPatternService;
import com.team33.financetracker.transaction.service.TransactionService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;
    private final TransactionPatternService transactionPatternService;
    private final TransactionEventPublisher eventPublisher;

    public TransactionController(TransactionService transactionService, 
                                 TransactionPatternService transactionPatternService,
                                 TransactionEventPublisher eventPublisher) {
        this.transactionService = transactionService;
        this.transactionPatternService = transactionPatternService;
        this.eventPublisher = eventPublisher;
    }

    @GetMapping("/search")
    public List<Transaction> searchTransactions(
            @RequestParam(required = false) TransactionStatus status,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return transactionService.searchTransactions(status, startDate, endDate);
    }

    @PutMapping("/{transactionId}/approve")
    public ResponseEntity<Transaction> approveTransaction(
            @PathVariable Long transactionId,
            @RequestParam Long approverId) {
        return ResponseEntity.ok(transactionService.approveTransaction(transactionId, approverId));
    }

    @PostMapping("/estimate")
    public ResponseEntity<TransferEstimateDTO> estimateTransfer(@RequestBody TransferEstimateRequest request) {
        return ResponseEntity.ok(transactionService.estimateTransfer(
                request.getAccountId(), request.getToAccountId(), request.getAmount()));
    }

    @PutMapping("/{transactionId}/void")
    public ResponseEntity<Transaction> voidTransaction(
            @PathVariable Long transactionId,
            @RequestBody(required = false) VoidTransactionRequest request) {
        String reason = request != null ? request.reason() : null;
        return ResponseEntity.ok(transactionService.voidTransaction(transactionId, reason));
    }

    @PostMapping
    public ResponseEntity<Transaction> createTransaction(@RequestBody Transaction transaction) {
        return ResponseEntity.ok(transactionService.createTransaction(transaction));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Transaction> getTransactionById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(transactionService.getTransactionById(id));
    }

    @GetMapping
    public ResponseEntity<List<Transaction>> getAllTransactions() {
        return ResponseEntity.ok(transactionService.getAllTransactions());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Transaction> updateTransaction(@PathVariable("id") Long id, @RequestBody TransactionUpdateDTO dto) {
        return ResponseEntity.ok(transactionService.updateTransaction(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTransaction(@PathVariable("id") Long id, Authentication authentication) {
        if (authentication == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        String role = authentication.getAuthorities().stream()
                .map(a -> a.getAuthority()).findFirst().orElse("");
        if (!role.equals("ROLE_ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required to delete transactions");
        }
        transactionService.deleteTransaction(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/analytics")
    public ResponseEntity<TransactionAnalyticsDTO> getAnalytics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(transactionService.getAnalytics(startDate, endDate));
    }

    @GetMapping("/analytics/dashboard")
    public ResponseEntity<TransactionAnalyticsDashboardDTO> getAnalyticsDashboard(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "startDate must not be after endDate");
        }
        transactionService.logAnalyticsViewed(startDate, endDate);
        return ResponseEntity.ok(transactionService.getAnalyticsDashboard(startDate, endDate));
    }

    @GetMapping("/metadata/search")
    public ResponseEntity<List<Transaction>> filterByMetadata(
            @RequestParam(required = false) String key,
            @RequestParam(required = false) String value) {
        return ResponseEntity.ok(transactionService.filterByMetadata(key, value));
    }

    @PutMapping("/{id}/complete")
    public ResponseEntity<Transaction> completeTransaction(@PathVariable("id") Long id) {
        return ResponseEntity.ok(transactionService.completeTransaction(id));
    }

    @GetMapping("/{transactionId}/details")
    public ResponseEntity<TransactionDetailsDTO> getTransactionDetails(@PathVariable Long transactionId) {
        return ResponseEntity.ok(transactionService.getTransactionDetails(transactionId));
    }

    @GetMapping("/user/{userId}/summary")
    public ResponseEntity<UserTransactionSummaryDTO> getUserTransactionSummary(@PathVariable Long userId) {
        return ResponseEntity.ok(transactionService.getUserTransactionSummary(userId));
    }

    @GetMapping("/user/{userId}/net-income")
    public ResponseEntity<NetIncomeDTO> getNetIncome(
            @PathVariable Long userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(transactionService.getNetIncome(userId, startDate, endDate));
    }

    @GetMapping("/user/{userId}/completed-count")
    public ResponseEntity<Long> getCompletedTransactionCount(@PathVariable Long userId) {
        return ResponseEntity.ok(transactionService.getCompletedTransactionCount(userId));
    }

    @GetMapping("/account/{accountId}/summary")
    public ResponseEntity<AccountTransactionSummaryDTO> getAccountTransactionSummary(
            @PathVariable Long accountId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(transactionService.getAccountTransactionSummary(accountId, startDate, endDate));
    }

    @GetMapping("/account/{accountId}/pending-count")
    public ResponseEntity<Integer> getPendingTransactionCount(@PathVariable Long accountId) {
        return ResponseEntity.ok(transactionService.getPendingTransactionCount(accountId));
    }

    @PostMapping("/{transactionId}/record-pattern")
    public ResponseEntity<String> recordPattern(
            @PathVariable Long transactionId,
            @RequestHeader(value = "Authorization", required = false) String token) {
        
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body("Missing or invalid token");
        }

        Transaction transaction = transactionService.getTransactionById(transactionId);

        if (transaction.getStatus() != TransactionStatus.COMPLETED) {
            return ResponseEntity.status(400).body("Transaction is not completed");
        }

        if (transaction.getType() == TransactionType.TRANSFER) {
            return ResponseEntity.ok("Transfer transaction skipped");
        }

        List<Object[]> userDetails = transactionService.getUserDetailsByTransactionId(transactionId);
        if (userDetails.isEmpty()) {
            return ResponseEntity.status(404).body("User not found for transaction");
        }
        
        Object[] row = userDetails.get(0);
        Long userId = ((Number) row[0]).longValue();
        String userName = (String) row[1];
        String preferences = (String) row[2];

        String categoryType = transaction.getType() == TransactionType.INCOME ? "INCOME_CATEGORY" : "EXPENSE_CATEGORY";

        boolean mutated = transactionPatternService.recordSpendingPattern(
                transactionId,
                userId,
                userName,
                preferences,
                transaction.getCategory().name(),
                categoryType,
                transaction.getAmount(),
                transaction.getTransactionDate()
        );

        if (mutated) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("transactionId", transactionId);
            payload.put("userId", userId);
            payload.put("category", transaction.getCategory().name());
            payload.put("amount", transaction.getAmount());
            eventPublisher.notifyObservers("PATTERN_RECORDED", payload);
        }

        return ResponseEntity.ok("Pattern recorded successfully");
    }
}
