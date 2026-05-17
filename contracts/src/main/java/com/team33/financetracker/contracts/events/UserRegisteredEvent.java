package com.team33.financetracker.contracts.events;

public record UserRegisteredEvent(Long userId, String email, String role) {}
