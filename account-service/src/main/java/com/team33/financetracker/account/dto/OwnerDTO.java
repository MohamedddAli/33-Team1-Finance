package com.team33.financetracker.account.dto;

public class OwnerDTO {
    private Long userId;

    public OwnerDTO() {}

    public OwnerDTO(Long userId) {
        this.userId = userId;
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
}
