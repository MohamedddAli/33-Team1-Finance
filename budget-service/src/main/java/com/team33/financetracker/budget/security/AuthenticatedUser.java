package com.team33.financetracker.budget.security;

public record AuthenticatedUser(Long uid, String role, String subject) {
}
