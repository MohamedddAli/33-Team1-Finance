package com.team33.financetracker.budget.service;

import com.team33.financetracker.budget.dto.OverspentBudgetDTO;

import java.math.BigDecimal;
import java.util.List;

public interface BudgetService {

    List<OverspentBudgetDTO> findOverspentBudgets(BigDecimal minOverspend, boolean warningNotSent);
}