package com.team33.financetracker.user.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "budget-service", url = "${feign.budget-service.url}")
public interface BudgetServiceClient {

    @GetMapping("/api/budgets/user/{userId}/active-count")
    int getActiveBudgetCount(@PathVariable("userId") Long userId);
}
