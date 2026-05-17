package com.team33.financetracker.reporting.saga.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Shape of {@code account.status-changed} as published by account-service
 * (S2). Field names mirror the publisher's POJO so Jackson can deserialize
 * without custom mapping; unknown fields are tolerated so the publisher can
 * evolve additively.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AccountStatusChangedEvent(
        Long accountId,
        Long userId,
        String oldStatus,
        String newStatus) {}
