package com.team33.financetracker.account.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AccountSummaryDTO {
    private Long accountId;
    private String name;
    private Double totalDeposits;
    private Double totalWithdrawals;
    private Double netChange;
    private Long transactionCount;
}