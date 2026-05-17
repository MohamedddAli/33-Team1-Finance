package com.team33.financetracker.transaction.client;

import com.team33.financetracker.transaction.dto.BudgetDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "budget-service", url = "${feign.budget-service.url}")
public interface BudgetServiceClient {

    @GetMapping("/api/budgets/user/{userId}/active")
    BudgetDTO getActiveBudget(@PathVariable("userId") Long userId,
                              @RequestParam("category") String category);
}
