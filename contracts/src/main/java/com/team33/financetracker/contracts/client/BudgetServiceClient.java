package com.team33.financetracker.contracts.client;

import com.team33.financetracker.contracts.BudgetDTO;
import com.team33.financetracker.contracts.BudgetSummaryDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@FeignClient(name = "budget-service", url = "${feign.budget-service.url}")
public interface BudgetServiceClient {
    @GetMapping("/api/budgets/user/{userId}/active-count")
    Integer getActiveBudgetCount(@PathVariable("userId") Long userId);

    @GetMapping("/api/budgets/user/{userId}/active")
    BudgetDTO getActiveBudget(@PathVariable("userId") Long userId, @RequestParam("category") String category);

    @GetMapping("/api/budgets/{id}")
    BudgetDTO getBudget(@PathVariable("id") Long id);

    @GetMapping("/api/budgets/user/{userId}/summary")
    BudgetSummaryDTO getBudgetSummary(@PathVariable("userId") Long userId,
                                      @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                      @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate);
}
