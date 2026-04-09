package com.team33.financetracker.budget.controller;

import com.team33.financetracker.budget.dto.PurgeBudgetResponseDto;
import com.team33.financetracker.budget.service.BudgetService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @DeleteMapping("/purge")
    public PurgeBudgetResponseDto purgeOldBudgets(@RequestParam int olderThanDays) {
        return budgetService.purgeOldBudgets(olderThanDays);
    }
}