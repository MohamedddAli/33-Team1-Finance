package com.team33.financetracker.transaction.service;

import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionSplit;
import com.team33.financetracker.transaction.model.SplitStatus;
import com.team33.financetracker.transaction.observer.TransactionEventPublisher;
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
    private final TransactionEventPublisher eventPublisher;

    public TransactionSplitService(TransactionSplitRepository transactionSplitRepository, TransactionRepository transactionRepository, TransactionEventPublisher eventPublisher) {
        this.transactionSplitRepository = transactionSplitRepository;
        this.transactionRepository = transactionRepository;
        this.eventPublisher = eventPublisher;
    }

    public TransactionSplit createTransactionSplit(Long transactionId, TransactionSplit split) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));

        split.setTransaction(transaction);

        if (split.getStatus() == null) {
            split.setStatus(SplitStatus.PENDING);
        }

        if (split.getSplitOrder() == null) {
            int maxOrder = transaction.getSplits().stream()
                    .mapToInt(TransactionSplit::getSplitOrder)
                    .max()
                    .orElse(0);
            split.setSplitOrder(maxOrder + 1);
        }

        transaction.getSplits().add(split);
        TransactionSplit savedSplit = transactionSplitRepository.save(split);
        eventPublisher.notifyObservers("TRANSACTION_SPLIT_CREATED", savedSplit);
        return savedSplit;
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

        TransactionSplit savedSplit = transactionSplitRepository.save(split);
        eventPublisher.notifyObservers("TRANSACTION_SPLIT_UPDATED", savedSplit);
        return savedSplit;
    }

    public void deleteTransactionSplit(Long id) {
        TransactionSplit split = getTransactionSplitById(id);
        transactionSplitRepository.delete(split);
        eventPublisher.notifyObservers("TRANSACTION_SPLIT_DELETED", split);
    }
}
