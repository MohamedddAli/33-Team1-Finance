package com.team33.financetracker.account.service;

import com.team33.financetracker.account.dto.AccountStatementAlertDTO;
import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatement;
import com.team33.financetracker.account.repository.AccountRepository;
import com.team33.financetracker.account.repository.AccountStatementRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AccountService {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private AccountStatementRepository accountStatementRepository;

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

    // S2-F9
    public List<AccountStatementAlertDTO> getAccountsWithExpiredStatements() {
        List<Account> accounts = accountRepository.findAccountsWithExpiredStatements();
        List<AccountStatementAlertDTO> result = new ArrayList<>();

        for (Account account : accounts) {
            List<AccountStatement> expiredStatements = account.getAccountStatements()
                    .stream()
                    .filter(s -> s.getExpiryDate() != null &&
                            s.getExpiryDate().isBefore(LocalDate.now()))
                    .collect(Collectors.toList());

            if (!expiredStatements.isEmpty()) {
                result.add(new AccountStatementAlertDTO(
                        account.getId(),
                        account.getName(),
                        account.getStatus().toString(),
                        expiredStatements,
                        expiredStatements.size()
                ));
            }
        }
        return result;
    }
}