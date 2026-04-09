package com.team33.financetracker.budget.service;

import com.team33.financetracker.budget.dto.OverspentBudgetDTO;
import com.team33.financetracker.budget.repository.BudgetRepository;
import com.team33.financetracker.budget.repository.OverspentBudgetProjection;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class BudgetServiceImpl implements BudgetService {

    private final BudgetRepository budgetRepository;

    public BudgetServiceImpl(BudgetRepository budgetRepository) {
        this.budgetRepository = budgetRepository;
    }

    @Override
    public List<OverspentBudgetDTO> findOverspentBudgets(BigDecimal minOverspend, boolean warningNotSent) {
        if (minOverspend == null || minOverspend.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(BAD_REQUEST, "minOverspend must be zero or greater");
        }

        return budgetRepository.findOverspentBudgets(minOverspend, warningNotSent)
                .stream()
                .map(this::toDto)
                .toList();
    }

    private OverspentBudgetDTO toDto(OverspentBudgetProjection projection) {
        BigDecimal overspendPercentage = projection.getOverspendPercentage() == null
                ? BigDecimal.ZERO
                : projection.getOverspendPercentage().setScale(2, RoundingMode.HALF_UP);

        return new OverspentBudgetDTO(
                projection.getBudgetId(),
                projection.getUserName(),
                projection.getCategory(),
                projection.getBudgetAmount(),
                projection.getSpentAmount(),
                overspendPercentage.doubleValue(),
                Boolean.TRUE.equals(projection.getWarningSent())
        );
    }
}