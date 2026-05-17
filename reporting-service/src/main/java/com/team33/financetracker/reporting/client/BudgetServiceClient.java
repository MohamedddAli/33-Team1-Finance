package com.team33.financetracker.reporting.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.Map;

@FeignClient(
        name = "reporting-budget-service-client",
        url = "${services.budget-service.url}"
)
public interface BudgetServiceClient {

    @GetMapping("/api/budgets/user/{userId}/summary")
    Map<String, Object> getBudgetPerformanceSummary(
            @PathVariable("userId") Long userId,
            @RequestParam("startDate") LocalDate startDate,
            @RequestParam("endDate") LocalDate endDate
    );
}