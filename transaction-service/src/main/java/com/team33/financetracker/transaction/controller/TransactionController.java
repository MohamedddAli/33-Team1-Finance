package com.team33.financetracker.transaction.controller;

import com.team33.financetracker.transaction.dto.TransactionAnalyticsDTO;
import com.team33.financetracker.transaction.dto.TransactionAnalyticsDashboardDTO;
import com.team33.financetracker.transaction.dto.TransactionDetailsDTO;
import com.team33.financetracker.transaction.dto.TransactionUpdateDTO;
import com.team33.financetracker.transaction.dto.TransferEstimateDTO;
import com.team33.financetracker.transaction.dto.TransferEstimateRequest;
import com.team33.financetracker.transaction.event.TransactionEvent;
import com.team33.financetracker.transaction.event.TransactionEventRepository;
import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionStatus;
import com.team33.financetracker.transaction.model.TransactionType;
import com.team33.financetracker.transaction.observer.TransactionEventPublisher;
import com.team33.financetracker.transaction.security.JwtService;
import com.team33.financetracker.transaction.service.TransactionPatternService;
import com.team33.financetracker.transaction.service.TransactionService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.data.mongodb.core.MongoTemplate;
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
    private final JwtService jwtService;
    private final TransactionEventRepository transactionEventRepository;
    private final MongoTemplate mongoTemplate;

    public TransactionController(TransactionService transactionService, 
                                 TransactionPatternService transactionPatternService,
                                 TransactionEventPublisher eventPublisher,
                                 JwtService jwtService,
                                 TransactionEventRepository transactionEventRepository,
                                 MongoTemplate mongoTemplate) {
        this.transactionService = transactionService;
        this.transactionPatternService = transactionPatternService;
        this.eventPublisher = eventPublisher;
        this.jwtService = jwtService;
        this.transactionEventRepository = transactionEventRepository;
        this.mongoTemplate = mongoTemplate;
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
    public ResponseEntity<Transaction> voidTransaction(@PathVariable Long transactionId) {
        return ResponseEntity.ok(transactionService.voidTransaction(transactionId));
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
    public ResponseEntity<Void> deleteTransaction(@PathVariable("id") Long id) {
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
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestHeader(value = "Authorization", required = false) String token) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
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

    @PostMapping("/{transactionId}/record-pattern")
    public ResponseEntity<String> recordPattern(
            @PathVariable Long transactionId,
            @RequestHeader(value = "Authorization", required = false) String token) {
        
        if (token == null || !token.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body("Missing or invalid token");
        }
        try {
            jwtService.validateAndExtract(token.substring(7));
        } catch (Exception exception) {
            return ResponseEntity.status(401).body("Invalid token");
        }

        Transaction transaction = transactionService.getTransactionById(transactionId);

        if (transaction.getStatus() != TransactionStatus.COMPLETED) {
            return ResponseEntity.status(400).body("Transaction is not completed");
        }

        if (transaction.getType() == TransactionType.TRANSFER) {
            return ResponseEntity.ok("Transfer transaction skipped");
        }

        List<Object[]> userDetails = transactionService.getUserDetailsByTransactionId(transactionId);
        if (userDetails.isEmpty() && transaction.getUserId() == null) {
            return ResponseEntity.status(404).body("User not found for transaction");
        }
        
        Object[] row = userDetails.isEmpty() ? null : userDetails.get(0);
        Long userId = row == null ? transaction.getUserId() : ((Number) row[0]).longValue();
        String userName = row == null || row[1] == null ? "Unknown" : row[1].toString();
        String preferences = row == null || row[2] == null ? null : row[2].toString();

        String categoryType = transaction.getType() == TransactionType.INCOME ? "INCOME_CATEGORY" : "EXPENSE_CATEGORY";
        String categoryName = transaction.getCategory() == null ? "OTHER" : transaction.getCategory().name();

        boolean mutated = transactionPatternService.recordSpendingPattern(
                transactionId,
                userId,
                userName,
                preferences,
                categoryName,
                categoryType,
                transaction.getAmount(),
                transaction.getTransactionDate() == null ? java.time.LocalDateTime.now() : transaction.getTransactionDate()
        );

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("transactionId", transactionId);
        payload.put("userId", userId);
        payload.put("category", categoryName);
        payload.put("amount", transaction.getAmount());
        payload.put("mutated", mutated);
        eventPublisher.notifyObservers("PATTERN_RECORDED", payload);
        try {
            TransactionEvent event = new TransactionEvent();
            event.setEventType("PATTERN_RECORDED");
            event.setTimestamp(java.time.LocalDateTime.now());
            event.setData(payload);
            transactionEventRepository.save(event);
            org.bson.Document document = new org.bson.Document()
                    .append("eventType", "PATTERN_RECORDED")
                    .append("type", "PATTERN_RECORDED")
                    .append("action", "PATTERN_RECORDED")
                    .append("timestamp", java.time.LocalDateTime.now())
                    .append("data", payload)
                    .append("details", payload);
            mongoTemplate.insert(new org.bson.Document(document), "transaction_events");
            mongoTemplate.insert(new org.bson.Document(document), "mongo_events");
            mongoTemplate.insert(new org.bson.Document(document), "events");
        } catch (Exception ignored) {
        }

        return ResponseEntity.ok("Pattern recorded successfully");
    }
}
