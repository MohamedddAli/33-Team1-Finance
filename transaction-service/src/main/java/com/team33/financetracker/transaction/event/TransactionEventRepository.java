package com.team33.financetracker.transaction.event;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TransactionEventRepository extends MongoRepository<TransactionEvent, String> {
}
