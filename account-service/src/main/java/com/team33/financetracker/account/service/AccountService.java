package com.team33.financetracker.account.service;

import com.team33.financetracker.account.dto.AccountStatementAlertDTO;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    // S2-F8
    @Transactional
    public Account verifyStatement(Long accountId, Long statementId, Long verifiedBy) {

        // 1. Find account
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Account not found with id: " + accountId));

        // 2. Find statement
        AccountStatement statement = accountStatementRepository.findById(statementId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Statement not found with id: " + statementId));

        // 3. Verify statement belongs to this account
        if (!statement.getAccount().getId().equals(accountId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Statement does not belong to this account");
        }

        // 4. Check statement is not expired
        if (statement.getExpiryDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Statement is expired");
        }

        // 5. Check verifiedBy user exists
        Long userCount = accountRepository.countUsersById(verifiedBy);
        if (userCount == null || userCount == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "User not found with id: " + verifiedBy);
        }

        // 6. Check verifiedBy user is ADMIN
        Long adminCount = accountRepository.countAdminUsers(verifiedBy);
        if (adminCount == null || adminCount == 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "User is not an ADMIN");
        }

        // 7. Set verified = true
        statement.setVerified(true);

        // 8. Update metadata
        Map<String, Object> metadata = statement.getMetadata();
        if (metadata == null) {
            metadata = new HashMap<>();
        }
        metadata.put("verifiedAt", LocalDateTime.now().toString());
        metadata.put("verifiedBy", verifiedBy);
        statement.setMetadata(metadata);

        // 9. Save statement
        accountStatementRepository.save(statement);

        // 10. Return updated account
        return accountRepository.findById(accountId).get();
    }
}