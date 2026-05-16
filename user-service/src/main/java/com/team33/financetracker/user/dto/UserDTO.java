package com.team33.financetracker.user.dto;

import com.team33.financetracker.user.model.UserRole;
import com.team33.financetracker.user.model.UserStatus;

import java.util.Map;

public class UserDTO {
    private Long id;
    private String name;
    private String email;
    private UserRole role;
    private UserStatus status;
    private Map<String, Object> preferences;

    public UserDTO() {}

    public UserDTO(Long id, String name, String email, UserRole role, UserStatus status, Map<String, Object> preferences) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.role = role;
        this.status = status;
        this.preferences = preferences;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public UserRole getRole() { return role; }
    public void setRole(UserRole role) { this.role = role; }
    public UserStatus getStatus() { return status; }
    public void setStatus(UserStatus status) { this.status = status; }
    public Map<String, Object> getPreferences() { return preferences; }
    public void setPreferences(Map<String, Object> preferences) { this.preferences = preferences; }
}
