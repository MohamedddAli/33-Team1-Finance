package com.team33.financetracker.contracts;

public record AccountDTO(Long id, Long userId, String name, String status, Double balance, String currency) {}
