package com.team33.financetracker.account.dto;

public class AccountsExistDTO {
    private Boolean allExist;

    public AccountsExistDTO() {}

    public AccountsExistDTO(Boolean allExist) {
        this.allExist = allExist;
    }

    public Boolean getAllExist() { return allExist; }
    public void setAllExist(Boolean allExist) { this.allExist = allExist; }
}
