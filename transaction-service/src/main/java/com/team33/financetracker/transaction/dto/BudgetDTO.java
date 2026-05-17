package com.team33.financetracker.transaction.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BudgetDTO(Long id, Long userId, String category, String status) {}
