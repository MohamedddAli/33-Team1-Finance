package com.team33.financetracker.transaction.service;

import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionStatus;
import com.team33.financetracker.transaction.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public List<Transaction> searchTransactions(TransactionStatus status, LocalDate startDate, LocalDate endDate) {
        return transactionRepository.findByStatusAndDateRange(
                status,
                startDate.atStartOfDay(),
                endDate.atTime(23, 59, 59)
        );
    }
}
