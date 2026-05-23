package com.team33.financetracker.transaction.service;

import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionStatus;
import com.team33.financetracker.transaction.model.TransactionSplit;
import com.team33.financetracker.transaction.model.SplitStatus;
import com.team33.financetracker.transaction.repository.TransactionRepository;
import com.team33.financetracker.transaction.repository.TransactionSplitRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class TransactionSplitService {

    private final TransactionSplitRepository transactionSplitRepository;
    private final TransactionRepository transactionRepository;

    public TransactionSplitService(TransactionSplitRepository transactionSplitRepository, TransactionRepository transactionRepository) {
        this.transactionSplitRepository = transactionSplitRepository;
        this.transactionRepository = transactionRepository;
    }

    public TransactionSplit createTransactionSplit(Long transactionId, TransactionSplit split) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
        if (transaction.getStatus() != TransactionStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Transaction status does not allow splitting");
        }

        split.setTransaction(transaction);

        double existingSplitTotal = transaction.getSplits().stream()
                .map(TransactionSplit::getAmount)
                .filter(java.util.Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .sum();
        if (split.getAmount() == null || split.getAmount() <= 0
                || existingSplitTotal + split.getAmount() > transaction.getAmount()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid split amount");
        }

        if (split.getStatus() == null) {
            split.setStatus(SplitStatus.PENDING);
        }

        if (split.getRecipientName() == null || split.getRecipientName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Recipient name is required");
        }

        if (split.getDescription() == null || split.getDescription().isBlank()) {
            split.setDescription("");
        }

        if (split.getSplitOrder() == null) {
            int maxOrder = transaction.getSplits().stream()
                    .mapToInt(TransactionSplit::getSplitOrder)
                    .max()
                    .orElse(0);
            split.setSplitOrder(maxOrder + 1);
        }

        transaction.getSplits().add(split);
        return transactionSplitRepository.save(split);
    }

    public TransactionSplit getTransactionSplitById(Long id) {
        return transactionSplitRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "TransactionSplit not found"));
    }

    public List<TransactionSplit> getAllTransactionSplits(Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
        return transaction.getSplits();
    }

    public TransactionSplit updateTransactionSplit(Long id, TransactionSplit splitDetails) {
        TransactionSplit split = getTransactionSplitById(id);
        if (splitDetails.getSplitOrder() != null) split.setSplitOrder(splitDetails.getSplitOrder());
        if (splitDetails.getRecipientName() != null) split.setRecipientName(splitDetails.getRecipientName());
        if (splitDetails.getAmount() != null) split.setAmount(splitDetails.getAmount());
        if (splitDetails.getDescription() != null) split.setDescription(splitDetails.getDescription());
        if (splitDetails.getStatus() != null) split.setStatus(splitDetails.getStatus());
        if (splitDetails.getMetadata() != null) split.setMetadata(splitDetails.getMetadata());

        return transactionSplitRepository.save(split);
    }

    public void deleteTransactionSplit(Long id) {
        TransactionSplit split = getTransactionSplitById(id);
        transactionSplitRepository.delete(split);
    }
}
