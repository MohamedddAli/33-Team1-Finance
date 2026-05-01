package com.team33.financetracker.budget.repository.mongo;

import com.team33.financetracker.budget.model.mongo.BudgetEvent;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface BudgetEventRepository extends MongoRepository<BudgetEvent, String> {
}
