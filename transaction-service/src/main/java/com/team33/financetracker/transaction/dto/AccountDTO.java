package com.team33.financetracker.transaction.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AccountDTO(Long id, Long userId, String status) {
    public AccountDTO(Long id, String status) {
        this(id, null, status);
    }
}
