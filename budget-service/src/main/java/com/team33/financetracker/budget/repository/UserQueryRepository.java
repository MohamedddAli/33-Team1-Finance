package com.team33.financetracker.budget.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class UserQueryRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional(readOnly = true)
    public boolean existsById(Long userId) {
        Number count = (Number) entityManager.createNativeQuery("""
                SELECT COUNT(*)
                FROM users
                WHERE id = :userId
                """)
                .setParameter("userId", userId)
                .getSingleResult();

        return count != null && count.longValue() > 0L;
    }
}
