package com.team33.financetracker.user.repository;

import com.team33.financetracker.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByPhone(String phone);

    @Query(value = "SELECT " +
            "u.id, " + "u.name, " + "COUNT(t.id) as total_transactions, " + "SUM(CASE WHEN t.status = 'COMPLETED' THEN 1 ELSE 0 END) as completed, " +
            "SUM(CASE WHEN t.status = 'VOIDED' THEN 1 ELSE 0 END) as voided, " + "COALESCE(SUM(CASE WHEN t.type = 'INCOME' AND t.status = 'COMPLETED' THEN t.amount ELSE 0 END), 0) as total_income, " +
            "COALESCE(SUM(CASE WHEN t.type = 'EXPENSE' AND t.status = 'COMPLETED' THEN t.amount ELSE 0 END), 0) as total_expenses " + "FROM users u " +
            "LEFT JOIN transactions t ON u.id = t.user_id " + "WHERE u.id = :userId " + "GROUP BY u.id, u.name", nativeQuery = true)
    List<Object[]> getUserTransactionSummary(@Param("userId") Long userId);

}
