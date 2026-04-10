package com.team33.financetracker.account.service;

import com.team33.financetracker.account.dto.AccountSummaryDTO;
import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.repository.AccountRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.List;

@Service
public class AccountService {

    @Autowired
    private AccountRepository accountRepository;

    // CREATE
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

    // S2-F3
    public AccountSummaryDTO getTransactionSummary(Long accountId, LocalDate startDate, LocalDate endDate) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found with id: " + accountId));

        Object[] row = accountRepository.getTransactionSummary(accountId, startDate, endDate);

        double totalDeposits    = row[0] != null ? ((Number) row[0]).doubleValue() : 0.0;
        double totalWithdrawals = row[1] != null ? ((Number) row[1]).doubleValue() : 0.0;
        long transactionCount   = row[2] != null ? ((Number) row[2]).longValue()   : 0L;
        double netChange        = totalDeposits - totalWithdrawals;

        return new AccountSummaryDTO(
                account.getId(),
                account.getName(),
                totalDeposits,
                totalWithdrawals,
                netChange,
                transactionCount
        );
    }
}