package com.team33.financetracker.account.client;

import com.team33.financetracker.account.client.dto.AccountTransactionSummaryDTO;
import com.team33.financetracker.account.exception.RemoteResourceNotFoundException;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "transaction-service", url = "${feign.transaction-service.url}")
public interface TransactionServiceClient {

    @GetMapping("/api/transactions/account/{accountId}/summary")
    AccountTransactionSummaryDTO getAccountTransactionSummary(
            @PathVariable("accountId") Long accountId,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate
    ) throws RemoteResourceNotFoundException;
    @GetMapping("/api/transactions/account/{accountId}/pending-count")
    int getPendingTransactionCount(@PathVariable("accountId") Long accountId)
            throws RemoteResourceNotFoundException;
}
