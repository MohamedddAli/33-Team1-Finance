package com.team33.financetracker.transaction.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Body of {@code PUT /api/transactions/{id}/void} (spec §8.4).
 * The single field carries a human-readable cause that propagates onto
 * the {@code transaction.voided} event so downstream consumers (and the
 * eventual audit trail) can reconstruct intent.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record VoidTransactionRequest(String reason) {}
