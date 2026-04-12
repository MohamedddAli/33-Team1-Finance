package com.team33.financetracker.account.dto;
import lombok.*;

import lombok.*;

@Getter @Setter @AllArgsConstructor @NoArgsConstructor
public class TopAccountDTO {
    private Long accountId;
    private String name;
    private Double balance;
}