package com.team33.financetracker.user.repository;

import com.team33.financetracker.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;


import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByPhone(String phone);

    @Query(value = "SELECT * FROM users u " +
                   "WHERE u.preferences ->> 'currency' = :currency",
           nativeQuery = true)
    List<User> findByCurrency(@Param("currency") String currency);

    @Query(value = "SELECT u.* FROM users u " +
                   "JOIN transactions t ON u.id = t.user_id " +
                   "WHERE u.preferences ->> 'currency' = :currency " +
                   "GROUP BY u.id " +
                   "HAVING COUNT(t.id) >= :minTransactions",
           nativeQuery = true)
    List<User> findByCurrencyAndMinTransactions(@Param("currency") String currency, @Param("minTransactions") int minTransactions);

    @Query(value = "SELECT u.id as userId, u.name as name, " +
                   "SUM(CASE WHEN t.type = 'INCOME' THEN t.amount ELSE -t.amount END) as netSavings, " +
                   "COUNT(t.id) as transactionCount " +
                   "FROM users u " +
                   "JOIN transactions t ON u.id = t.user_id " +
                   "WHERE t.date BETWEEN :startDate AND :endDate AND t.status = 'COMPLETED' " +
                   "GROUP BY u.id, u.name " +
                   "ORDER BY netSavings DESC " +
                   "LIMIT :limit", nativeQuery = true)
    List<Object[]> findTopSaversNative(@Param("startDate") LocalDateTime startDate, 
                                       @Param("endDate") LocalDateTime endDate, 
                                       @Param("limit") int limit);

    @Query(value = "SELECT * FROM users WHERE preferences ->> :key = :value", nativeQuery = true)
    List<User> findByPreference(@Param("key") String key, @Param("value") String value);

    @Query(value = "SELECT COUNT(*) FROM budgets WHERE user_id = :userId AND status = 'ACTIVE'", nativeQuery = true)
    Long countActiveBudgets(@Param("userId") Long userId);

    @Modifying
    @Query(value = "UPDATE transactions SET status = 'VOIDED' WHERE user_id = :userId AND status = 'PENDING'", nativeQuery = true)
    void voidPendingTransactions(@Param("userId") Long userId);

    @Query(value = "SELECT " +
                   "u.id, " +
                   "u.name, " +
                   "COUNT(t.id) as total_transactions, " +
                   "SUM(CASE WHEN t.status = 'COMPLETED' THEN 1 ELSE 0 END) as completed, " +
                   "SUM(CASE WHEN t.status = 'VOIDED' THEN 1 ELSE 0 END) as voided, " +
                   "COALESCE(SUM(CASE WHEN t.type = 'INCOME' AND t.status = 'COMPLETED' THEN t.amount ELSE 0 END), 0) as total_income, " +
                   "COALESCE(SUM(CASE WHEN t.type = 'EXPENSE' AND t.status = 'COMPLETED' THEN t.amount ELSE 0 END), 0) as total_expenses " +
                   "FROM users u " +
                   "LEFT JOIN transactions t ON u.id = t.user_id " +
                   "WHERE u.id = :userId " +
                   "GROUP BY u.id, u.name", nativeQuery = true)
    List<Object[]> getUserTransactionSummary(@Param("userId") Long userId);

    @Query(value = "SELECT * FROM users WHERE " +
                   "(:name IS NULL OR LOWER(name) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
                   "(:email IS NULL OR LOWER(email) LIKE LOWER(CONCAT('%', :email, '%'))) AND " +
                   "(:role IS NULL OR role = CAST(:role AS text))",
           nativeQuery = true)
    List<User> searchUsers(@Param("name") String name,
                           @Param("email") String email,
                           @Param("role") String role);
}
