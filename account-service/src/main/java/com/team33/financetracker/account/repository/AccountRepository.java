package com.team33.financetracker.account.repository;

import com.team33.financetracker.account.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    // S2-F8
    @Query(value = """
        SELECT COUNT(*) FROM users
        WHERE id = :userId AND role = 'ADMIN'
        """, nativeQuery = true)
    Long countAdminUsers(@Param("userId") Long userId);

    @Query(value = """
        SELECT COUNT(*) FROM users
        WHERE id = :userId
        """, nativeQuery = true)
    Long countUsersById(@Param("userId") Long userId);
}