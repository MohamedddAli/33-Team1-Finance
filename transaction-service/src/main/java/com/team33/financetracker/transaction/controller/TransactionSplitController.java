package com.team33.financetracker.transaction.controller;

import com.team33.financetracker.transaction.model.TransactionSplit;
import com.team33.financetracker.transaction.service.TransactionSplitService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transactions/{transactionId}/splits")
public class TransactionSplitController {

    private final TransactionSplitService transactionSplitService;

    public TransactionSplitController(TransactionSplitService transactionSplitService) {
        this.transactionSplitService = transactionSplitService;
    }

    @PostMapping
    public ResponseEntity<TransactionSplit> createTransactionSplit(
            @PathVariable("transactionId") Long transactionId,
            @RequestBody TransactionSplit split) {
        return ResponseEntity.ok(transactionSplitService.createTransactionSplit(transactionId, split));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionSplit> getTransactionSplitById(
            @PathVariable("transactionId") Long transactionId,
            @PathVariable("id") Long id) {
        return ResponseEntity.ok(transactionSplitService.getTransactionSplitById(id));
    }

    @GetMapping
    public ResponseEntity<List<TransactionSplit>> getAllTransactionSplits(
            @PathVariable("transactionId") Long transactionId) {
        return ResponseEntity.ok(transactionSplitService.getAllTransactionSplits(transactionId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransactionSplit> updateTransactionSplit(
            @PathVariable("transactionId") Long transactionId,
            @PathVariable("id") Long id,
            @RequestBody TransactionSplit split) {
        return ResponseEntity.ok(transactionSplitService.updateTransactionSplit(id, split));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTransactionSplit(
            @PathVariable("transactionId") Long transactionId,
            @PathVariable("id") Long id) {
        transactionSplitService.deleteTransactionSplit(id);
        return ResponseEntity.noContent().build();
    }
}
