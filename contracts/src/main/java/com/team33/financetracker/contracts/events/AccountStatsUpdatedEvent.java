package com.team33.financetracker.contracts.events;

public record AccountStatsUpdatedEvent(Long accountId, int transactionDelta, Double balanceDelta) {}
