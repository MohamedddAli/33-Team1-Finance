package com.team33.financetracker.transaction.service;

import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionStatus;
import com.team33.financetracker.transaction.model.TransactionType;
import com.team33.financetracker.transaction.repository.TransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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

    @Transactional
    public Transaction approveTransaction(Long transactionId, Long approverId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));

        if (transaction.getStatus() != TransactionStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PENDING transactions can be approved");
        }

        String role = transactionRepository.findUserRoleById(approverId);
        if (role == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
        if (!"ADMIN".equals(role)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User is not an ADMIN");
        }

        transaction.setApproverId(approverId);
        transaction.setStatus(TransactionStatus.APPROVED);

        if (transaction.getType() == TransactionType.INCOME) {
            transactionRepository.updateAccountBalance(transaction.getAccountId(), transaction.getAmount());
        } else if (transaction.getType() == TransactionType.EXPENSE) {
            transactionRepository.updateAccountBalance(transaction.getAccountId(), -transaction.getAmount());
        } else if (transaction.getType() == TransactionType.TRANSFER) {
            transactionRepository.updateAccountBalance(transaction.getAccountId(), -transaction.getAmount());
            transactionRepository.updateAccountBalance(transaction.getToAccountId(), transaction.getAmount());
        }

        return transactionRepository.save(transaction);
    }
}
