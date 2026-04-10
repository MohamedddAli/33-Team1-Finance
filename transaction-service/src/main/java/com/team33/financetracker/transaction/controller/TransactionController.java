package com.team33.financetracker.transaction.controller;

import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.service.TransactionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PutMapping("/{id}/complete")
    public ResponseEntity<Transaction> completeTransaction(@PathVariable Long id) {
        return ResponseEntity.ok(transactionService.completeTransaction(id));
    }
}