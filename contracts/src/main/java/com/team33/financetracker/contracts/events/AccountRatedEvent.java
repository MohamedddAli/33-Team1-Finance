package com.team33.financetracker.contracts.events;

public record AccountRatedEvent(Long accountId, Long statementId, Double rating) {}
