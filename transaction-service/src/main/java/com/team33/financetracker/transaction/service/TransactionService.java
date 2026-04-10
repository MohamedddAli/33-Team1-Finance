package com.team33.financetracker.transaction.service;

import com.team33.financetracker.transaction.dto.TransferEstimateDTO;
import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionStatus;
import com.team33.financetracker.transaction.model.TransactionType;
import com.team33.financetracker.transaction.repository.TransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public List<Transaction> searchTransactions(TransactionStatus status, LocalDate startDate, LocalDate endDate) {
        return transactionRepository.findByStatusAndDateRange(status, startDate, endDate);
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
            transactionRepository.updateAccountBalance(transaction.getAccountId(), transaction.getAmount().negate());
        } else if (transaction.getType() == TransactionType.TRANSFER) {
            transactionRepository.updateAccountBalance(transaction.getAccountId(), transaction.getAmount().negate());
            transactionRepository.updateAccountBalance(transaction.getToAccountId(), transaction.getAmount());
        }

        return transactionRepository.save(transaction);
    }

    public TransferEstimateDTO estimateTransfer(Long accountId, Long toAccountId, BigDecimal amount) {
        if (transactionRepository.countAccountById(accountId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Source account not found");
        }
        if (transactionRepository.countAccountById(toAccountId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Destination account not found");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must be positive");
        }

        BigDecimal minAmount = amount.multiply(new BigDecimal("0.8"));
        BigDecimal maxAmount = amount.multiply(new BigDecimal("1.2"));
        int similarCount = transactionRepository.countSimilarActiveTransactions(minAmount, maxAmount);

        double feePercentage;
        if (similarCount <= 10) {
            feePercentage = 0.5;
        } else if (similarCount <= 25) {
            feePercentage = 1.0;
        } else {
            feePercentage = 2.0;
        }

        BigDecimal transferFee = amount.multiply(BigDecimal.valueOf(feePercentage))
                .divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
        BigDecimal netTransfer = amount.subtract(transferFee);

        return new TransferEstimateDTO(amount, transferFee, netTransfer, feePercentage);
    }

    @Transactional
    public Transaction voidTransaction(Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));

        if (transaction.getStatus() != TransactionStatus.PENDING && transaction.getStatus() != TransactionStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PENDING or APPROVED transactions can be voided");
        }

        if (transaction.getStatus() == TransactionStatus.APPROVED) {
            if (transaction.getType() == TransactionType.INCOME) {
                transactionRepository.updateAccountBalance(transaction.getAccountId(), transaction.getAmount().negate());
            } else if (transaction.getType() == TransactionType.EXPENSE) {
                transactionRepository.updateAccountBalance(transaction.getAccountId(), transaction.getAmount());
            } else if (transaction.getType() == TransactionType.TRANSFER) {
                transactionRepository.updateAccountBalance(transaction.getAccountId(), transaction.getAmount());
                transactionRepository.updateAccountBalance(transaction.getToAccountId(), transaction.getAmount().negate());
            }
        }

        transaction.setStatus(TransactionStatus.VOIDED);

        return transactionRepository.save(transaction);
    }
}
