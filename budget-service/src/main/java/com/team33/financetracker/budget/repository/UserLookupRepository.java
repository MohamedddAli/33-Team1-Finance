package com.team33.financetracker.budget.repository;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;

@Repository
public class UserLookupRepository {

    private final EntityManager entityManager;

    public UserLookupRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public boolean existsById(Long userId) {
        Number count = (Number) entityManager.createNativeQuery("SELECT COUNT(*) FROM users WHERE id = :userId")
                .setParameter("userId", userId)
                .getSingleResult();
        return count.longValue() > 0;
    }
}