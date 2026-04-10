package com.team33.financetracker.transaction.service;

import com.team33.financetracker.transaction.dto.TransactionUpdateDTO;
import com.team33.financetracker.transaction.model.*;
import com.team33.financetracker.transaction.repository.TransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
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

    public Transaction getTransactionById(Long id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
    }

    public List<Transaction> getAllTransactions() {
        return transactionRepository.findAll();
    }

    @Transactional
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
    public void deleteTransaction(Long id) {
        Transaction transaction = getTransactionById(id);
        transactionRepository.delete(transaction);
    }

    public List<Transaction> filterByMetadata(String key, String value) {
        if (key == null || key.isBlank() || value == null || value.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Both 'key' and 'value' query parameters are required");
        }
        return transactionRepository.findByMetadataField(key, value);
    }
}