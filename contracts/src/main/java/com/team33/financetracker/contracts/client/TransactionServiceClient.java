package com.team33.financetracker.contracts.client;

import com.team33.financetracker.contracts.AccountTransactionSummaryDTO;
import com.team33.financetracker.contracts.NetIncomeDTO;
import com.team33.financetracker.contracts.TransactionDTO;
import com.team33.financetracker.contracts.UserTransactionSummaryDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@FeignClient(name = "transaction-service", url = "${feign.transaction-service.url}")
public interface TransactionServiceClient {
    @GetMapping("/api/transactions/user/{userId}/summary")
    UserTransactionSummaryDTO getUserTransactionSummary(@PathVariable("userId") Long userId);

    @GetMapping("/api/transactions/user/{userId}/net-income")
    NetIncomeDTO getNetIncome(@PathVariable("userId") Long userId,
                              @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                              @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate);

    @GetMapping("/api/transactions/user/{userId}/completed-count")
    Long getCompletedTransactionCount(@PathVariable("userId") Long userId);

    @GetMapping("/api/transactions/account/{accountId}/summary")
    AccountTransactionSummaryDTO getAccountTransactionSummary(@PathVariable("accountId") Long accountId,
                                                              @RequestParam(value = "startDate", required = false) LocalDate startDate,
                                                              @RequestParam(value = "endDate", required = false) LocalDate endDate);

    @GetMapping("/api/transactions/account/{accountId}/pending-count")
    Integer getPendingTransactionCount(@PathVariable("accountId") Long accountId);

    @GetMapping("/api/transactions/{transactionId}")
    TransactionDTO getTransaction(@PathVariable("transactionId") Long transactionId);
}
