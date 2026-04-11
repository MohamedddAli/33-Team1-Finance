package com.team33.financetracker.account.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class FreezeAccountRequest {
    private String status;
}