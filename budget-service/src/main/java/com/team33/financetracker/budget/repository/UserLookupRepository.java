package com.team33.financetracker.budget.repository;

import org.springframework.stereotype.Repository;

@Repository
public class UserLookupRepository {

    public boolean existsById(Long userId) {
        throw new UnsupportedOperationException("Use UserServiceClient instead of querying users from budget-service");
    }
}
