package com.team33.financetracker.account.service;
import com.team33.financetracker.account.model.AccountStatus;
import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.repository.AccountRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class AccountService {

    @Autowired
    private AccountRepository accountRepository;

    // 1. CREATE
    public Account createAccount(Account account) {
        return accountRepository.save(account);
    }

    // 2. READ ALL
    public List<Account> getAllAccounts() {
        return accountRepository.findAll();
    }

    // 3. READ ONE
    public Account getAccountById(Long id) {
        return accountRepository.findById(id).orElse(null);
    }

    // 4. DELETE
    public void deleteAccount(Long id) {
        accountRepository.deleteById(id);
    }

    public List<Account> searchAccounts(AccountStatus status, Double min, Double max) {
        if (min > max) {
            throw new IllegalArgumentException("Min balance cannot be greater than max balance");
        }
        return accountRepository.findByStatusAndBalanceBetweenOrderByBalanceDesc(status, min, max);
    }

}