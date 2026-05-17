package com.team33.financetracker.contracts;

import java.time.LocalDate;

public record FinancialGoalDTO(Long id, String name, Double targetAmount, Double currentAmount, LocalDate deadline) {}
