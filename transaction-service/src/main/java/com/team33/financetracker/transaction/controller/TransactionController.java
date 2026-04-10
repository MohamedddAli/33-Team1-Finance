package com.team33.financetracker.transaction.controller;

import com.team33.financetracker.transaction.dto.SplitRequestDTO;
import com.team33.financetracker.transaction.dto.TransactionDetailsDTO;
import com.team33.financetracker.transaction.dto.TransferEstimateDTO;
import com.team33.financetracker.transaction.dto.TransferEstimateRequest;
import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionStatus;
import com.team33.financetracker.transaction.service.TransactionService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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

    @PostMapping("/{transactionId}/splits")
    public ResponseEntity<Transaction> addSplits(
            @PathVariable Long transactionId,
            @RequestBody List<SplitRequestDTO> splitRequests) {
        return ResponseEntity.ok(transactionService.addSplits(transactionId, splitRequests));
    }

    @GetMapping("/{transactionId}/details")
    public ResponseEntity<TransactionDetailsDTO> getTransactionDetails(@PathVariable Long transactionId) {
        return ResponseEntity.ok(transactionService.getTransactionDetails(transactionId));
    }
}
