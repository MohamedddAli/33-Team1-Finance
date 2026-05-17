package com.team33.financetracker.contracts;

import java.util.List;
import java.util.Map;

public record UserProfileDTO(Long id, String name, String email, String role, String status,
                             String defaultCurrency, Map<String, Object> preferences,
                             List<FinancialGoalDTO> financialGoals) {}
