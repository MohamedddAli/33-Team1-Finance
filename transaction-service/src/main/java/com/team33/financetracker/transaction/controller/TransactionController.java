package com.team33.financetracker.transaction.controller;

import com.team33.financetracker.transaction.dto.TransactionAnalyticsDTO;
import com.team33.financetracker.transaction.dto.TransactionAnalyticsDashboardDTO;
import com.team33.financetracker.transaction.dto.TransactionDetailsDTO;
import com.team33.financetracker.transaction.dto.TransactionUpdateDTO;
import com.team33.financetracker.transaction.dto.TransferEstimateDTO;
import com.team33.financetracker.transaction.dto.TransferEstimateRequest;
import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionStatus;
import com.team33.financetracker.transaction.service.TransactionService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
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
}
