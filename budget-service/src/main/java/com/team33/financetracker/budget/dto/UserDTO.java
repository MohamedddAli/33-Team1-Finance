package com.team33.financetracker.budget.dto;

public record UserDTO(
        Long id,
        String name,
        String username,
        String email
) {
    public String displayName() {
        if (name != null && !name.isBlank()) {
            return name;
        }
        if (username != null && !username.isBlank()) {
            return username;
        }
        if (email != null && !email.isBlank()) {
            return email;
        }
        return "Unknown User";
    }
}
