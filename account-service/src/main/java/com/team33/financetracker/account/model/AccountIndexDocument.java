package com.team33.financetracker.account.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;

@Document(indexName = "accounts")
public class AccountIndexDocument {
    @Id
    private Long id;
    private String name;
    private AccountType type;
    private AccountStatus status;
    private Double balance;
    private Double rating;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public AccountType getType() { return type; }
    public void setType(AccountType type) { this.type = type; }
    public AccountStatus getStatus() { return status; }
    public void setStatus(AccountStatus status) { this.status = status; }
    public Double getBalance() { return balance; }
    public void setBalance(Double balance) { this.balance = balance; }
    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }
}
