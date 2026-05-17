package com.team33.financetracker.contracts;

import java.util.Map;

public record AccountBalanceSummaryDTO(Long activeAccountCount, Double totalBalance, Map<String, Double> currencyBreakdown) {}
