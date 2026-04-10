package com.team33.financetracker.user.repository;

import com.team33.financetracker.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.team33.financetracker.user.dto.TopSaverDTO;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByPhone(String phone);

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
}
