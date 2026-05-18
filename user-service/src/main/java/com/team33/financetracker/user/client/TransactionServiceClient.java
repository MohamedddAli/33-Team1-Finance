package com.team33.financetracker.user.client;

import com.team33.financetracker.user.dto.NetIncomeDTO;
import com.team33.financetracker.user.dto.UserTransactionSummaryDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "transaction-service", url = "${feign.transaction-service.url}")
public interface TransactionServiceClient {

    @GetMapping("/api/transactions/user/{userId}/summary")
    UserTransactionSummaryDTO getUserTransactionSummary(@PathVariable("userId") Long userId);

    @GetMapping("/api/transactions/user/{userId}/net-income")
    NetIncomeDTO getUserNetIncome(
            @PathVariable("userId") Long userId,
            @RequestParam String startDate,
            @RequestParam String endDate
    );

    @GetMapping("/api/transactions/user/{userId}/completed-count")
    long getCompletedTransactionCount(@PathVariable("userId") Long userId);
}
