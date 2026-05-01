package com.team33.financetracker.user.dto;

import java.util.List;
import java.util.Map;

public class UserProfileDTO {
    private Long userId;
    private String name;
    private String email;
    private String phone;
    private Map<String, Object> preferences;
    private List<FinancialGoalDTO> financialGoals;
    private Integer totalGoals;

    public UserProfileDTO() {
    }

    public UserProfileDTO(Long userId, String name, String email, String phone, Map<String, Object> preferences, List<FinancialGoalDTO> financialGoals, Integer totalGoals) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.preferences = preferences;
        this.financialGoals = financialGoals;
        this.totalGoals = totalGoals;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Map<String, Object> getPreferences() {
        return preferences;
    }

    public void setPreferences(Map<String, Object> preferences) {
        this.preferences = preferences;
    }

    public List<FinancialGoalDTO> getFinancialGoals() {
        return financialGoals;
    }

    public void setFinancialGoals(List<FinancialGoalDTO> financialGoals) {
        this.financialGoals = financialGoals;
    }

    public Integer getTotalGoals() {
        return totalGoals;
    }

    public void setTotalGoals(Integer totalGoals) {
        this.totalGoals = totalGoals;
    }
}
