package com.team33.financetracker.budget.service;

import com.team33.financetracker.budget.dto.PurgeBudgetResponseDto;
import com.team33.financetracker.budget.repository.BudgetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class BudgetServiceImpl implements BudgetService {

    private final BudgetRepository budgetRepository;

    public BudgetServiceImpl(BudgetRepository budgetRepository) {
        this.budgetRepository = budgetRepository;
    }

    @Override
    @Transactional
    public PurgeBudgetResponseDto purgeOldBudgets(int olderThanDays) {
        if (olderThanDays < 0) {
            throw new ResponseStatusException(BAD_REQUEST, "olderThanDays must be zero or greater");
        }

        LocalDateTime cutoff = LocalDateTime.now().minusDays(olderThanDays);
        long deletedCount = budgetRepository.countPurgeableBudgets(cutoff);

        if (deletedCount > 0) {
            budgetRepository.purgeOldBudgets(cutoff);
        }

        return new PurgeBudgetResponseDto(deletedCount);
    }
}