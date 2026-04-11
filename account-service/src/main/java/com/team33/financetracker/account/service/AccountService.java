package com.team33.financetracker.account.service;

import com.team33.financetracker.account.dto.TopAccountDTO;
import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatement;
import com.team33.financetracker.account.model.AccountStatus;
import com.team33.financetracker.account.repository.AccountRepository;
import com.team33.financetracker.account.repository.AccountStatementRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;

@Service
public class AccountService {

    @Autowired
    private AccountRepository accountRepository;

    // Feature 2: Top Balance Report
    public List<TopAccountDTO> getTopAccounts(int limit) {
        return accountRepository.findTopBalanceAccounts(limit).stream()
                .map(row -> new TopAccountDTO(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        (Double) row[2]
                )).toList();
    }

    // 1. CREATE
    public Account createAccount(Account account) {
        return accountRepository.save(account);
    }

    // READ ALL
    public List<Account> getAllAccounts() {
        return accountRepository.findAll();
    }

    // READ ONE
    public Account getAccountById(Long id) {
        return accountRepository.findById(id).orElse(null);
    }

    // DELETE
    public void deleteAccount(Long id) {
        accountRepository.deleteById(id);
    }

    // S2-F7
    @Transactional
    public void rateAccount(Long accountId, Long statementId, Integer rating) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found with id: " + accountId));

        if (rating < 1 || rating > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Rating must be between 1 and 5");
        }

        AccountStatement statement = accountStatementRepository.findById(statementId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Statement not found with id: " + statementId));

        if (!statement.getAccount().getId().equals(accountId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Statement does not belong to this account");
        }

        if (!statement.getVerified()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Statement is not verified");
        }

        double currentRating = account.getRating() != null ? account.getRating() : 0.0;
        int totalRatings = account.getTotalRatings() != null ? account.getTotalRatings() : 0;
        double newRating = ((currentRating * totalRatings) + rating) / (totalRatings + 1);

        account.setRating(newRating);
        account.setTotalRatings(totalRatings + 1);
        accountRepository.save(account);
    }
}