package com.team33.financetracker.budget.service;

import com.team33.financetracker.budget.dto.BudgetPerformanceDTO;
import com.team33.financetracker.budget.exception.ResourceNotFoundException;
import com.team33.financetracker.budget.repository.BudgetPerformanceProjection;
import com.team33.financetracker.budget.repository.BudgetRepository;
import com.team33.financetracker.budget.repository.UserLookupRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class BudgetServiceImpl implements BudgetService {

    private final BudgetRepository budgetRepository;
    private final UserLookupRepository userLookupRepository;

    public BudgetServiceImpl(BudgetRepository budgetRepository, UserLookupRepository userLookupRepository) {
        this.budgetRepository = budgetRepository;
        this.userLookupRepository = userLookupRepository;
    }

    @Override
    public BudgetPerformanceDTO getBudgetPerformanceSummary(Long userId, LocalDate startDate, LocalDate endDate) {
        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(BAD_REQUEST, "startDate must be on or before endDate");
        }

        if (!userLookupRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found with id " + userId);
        }

        BudgetPerformanceProjection summary = budgetRepository.getBudgetPerformanceSummary(userId, startDate, endDate);
        BigDecimal averageUtilization = summary.getAverageUtilization() == null
                ? BigDecimal.ZERO
                : summary.getAverageUtilization().setScale(1, RoundingMode.HALF_UP);

        return new BudgetPerformanceDTO(
                userId,
                defaultLong(summary.getTotalBudgets()),
                defaultDecimal(summary.getTotalBudgeted()),
                defaultDecimal(summary.getTotalSpent()),
                averageUtilization.doubleValue(),
                defaultLong(summary.getExceededCount())
        );
    }

    private long defaultLong(Long value) {
        return value == null ? 0L : value;
    }

    private BigDecimal defaultDecimal(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}