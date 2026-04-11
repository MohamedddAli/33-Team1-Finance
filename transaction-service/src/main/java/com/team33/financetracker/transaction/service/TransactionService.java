package com.team33.financetracker.transaction.service;

import com.team33.financetracker.transaction.dto.SplitDetailsDTO;
import com.team33.financetracker.transaction.dto.TransactionDetailsDTO;
import com.team33.financetracker.transaction.dto.TransactionUpdateDTO;
import com.team33.financetracker.transaction.dto.TransferEstimateDTO;
import com.team33.financetracker.transaction.model.*;
import com.team33.financetracker.transaction.repository.TransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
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

    public TransferEstimateDTO estimateTransfer(Long accountId, Long toAccountId, Double amount) {
        if (transactionRepository.countAccountById(accountId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Source account not found");
        }
        if (transactionRepository.countAccountById(toAccountId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Destination account not found");
        }
        if (amount == null || amount <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must be positive");
        }

        Double minAmount = amount * 0.8;
        Double maxAmount = amount * 1.2;
        int similarCount = transactionRepository.countSimilarActiveTransactions(minAmount, maxAmount);

        double feePercentage;
        if (similarCount <= 10) {
            feePercentage = 0.5;
        } else if (similarCount <= 25) {
            feePercentage = 1.0;
        } else {
            feePercentage = 2.0;
        }

        Double transferFee = amount * feePercentage / 100;
        Double netTransfer = amount - transferFee;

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
                transactionRepository.updateAccountBalance(transaction.getAccountId(), transaction.getAmount());
            } else if (transaction.getType() == TransactionType.EXPENSE) {
                transactionRepository.updateAccountBalance(transaction.getAccountId(), transaction.getAmount());
            } else if (transaction.getType() == TransactionType.TRANSFER) {
                transactionRepository.updateAccountBalance(transaction.getAccountId(), transaction.getAmount());
                transactionRepository.updateAccountBalance(transaction.getToAccountId(), transaction.getAmount());
            }
        }

        transaction.setStatus(TransactionStatus.VOIDED);

        return transactionRepository.save(transaction);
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

    public TransactionDetailsDTO getTransactionDetails(Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));

        TransactionDetailsDTO dto = new TransactionDetailsDTO();
        dto.setTransactionId(transaction.getId());
        dto.setAccountId(transaction.getAccountId());
        dto.setUserId(transaction.getUserId());
        dto.setStatus(transaction.getStatus());
        dto.setAmount(transaction.getAmount());
        dto.setMetadata(transaction.getMetadata());

        long totalSplits = transaction.getSplits().size();
        long settledSplits = transaction.getSplits().stream()
                .filter(s -> s.getStatus() == SplitStatus.SETTLED)
                .count();

        dto.setTotalSplits(totalSplits);
        dto.setSettledSplits(settledSplits);

        List<SplitDetailsDTO> splitDtos = transaction.getSplits().stream()
                .sorted(java.util.Comparator.comparing(TransactionSplit::getSplitOrder))
                .map(s -> {
                    SplitDetailsDTO splitDto = new SplitDetailsDTO();
                    splitDto.setId(s.getId());
                    splitDto.setSplitOrder(s.getSplitOrder());
                    splitDto.setRecipientName(s.getRecipientName());
                    splitDto.setAmount(s.getAmount());
                    splitDto.setDescription(s.getDescription());
                    splitDto.setStatus(s.getStatus());
                    splitDto.setMetadata(s.getMetadata());
                    return splitDto;
                })
                .collect(java.util.stream.Collectors.toList());

        dto.setSplits(splitDtos);

        return dto;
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

    @Transactional
    public Transaction completeTransaction(Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Transaction not found"));

        if (transaction.getStatus() != TransactionStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only APPROVED transactions can be completed");
        }

        transaction.setStatus(TransactionStatus.COMPLETED);
        transaction.setCompletedAt(LocalDateTime.now());

        transactionRepository.addAmountToMatchingBudget(
                transaction.getUserId(),
                transaction.getCategory().name(),
                transaction.getAmount(),
                transaction.getTransactionDate().toLocalDate()
        );

        return transactionRepository.save(transaction);
    }
}