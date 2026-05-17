package com.team33.financetracker.account.repository;

import com.team33.financetracker.account.model.AccountEvent;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AccountEventRepository extends MongoRepository<AccountEvent, String> {
}
