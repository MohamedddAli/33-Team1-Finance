package com.team33.financetracker.reporting.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Map;

@FeignClient(
        name = "reporting-transaction-service-client",
        url = "${services.transaction-service.url}"
)
public interface TransactionServiceClient {

    @GetMapping("/api/transactions")
    List<Map<String, Object>> getAllTransactions();
}