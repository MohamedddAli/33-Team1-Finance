package com.team33.financetracker.transaction.service;

import com.team33.financetracker.transaction.dto.TransactionAnalyticsDTO;
import com.team33.financetracker.transaction.dto.TransactionUpdateDTO;
import com.team33.financetracker.transaction.model.*;
import com.team33.financetracker.transaction.repository.TransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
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
}