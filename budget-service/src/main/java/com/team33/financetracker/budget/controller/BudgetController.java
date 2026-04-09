package com.team33.financetracker.budget.controller;

import com.team33.financetracker.budget.dto.OverspentBudgetDTO;
import com.team33.financetracker.budget.service.BudgetService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @GetMapping("/overspent")
    public List<OverspentBudgetDTO> findOverspentBudgets(
            @RequestParam BigDecimal minOverspend,
            @RequestParam boolean warningNotSent
    ) {
        return budgetService.findOverspentBudgets(minOverspend, warningNotSent);
    }
}