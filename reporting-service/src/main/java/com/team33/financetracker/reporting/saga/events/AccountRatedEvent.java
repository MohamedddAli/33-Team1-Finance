package com.team33.financetracker.reporting.saga.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Shape of {@code account.rated} as published by account-service (S2).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AccountRatedEvent(
        Long accountId,
        Long statementId,
        Double rating) {}
