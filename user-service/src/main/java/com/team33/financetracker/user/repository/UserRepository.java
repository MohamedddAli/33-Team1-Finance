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


    @Query(value = "SELECT * FROM users WHERE preferences ->> :key = :value", nativeQuery = true)
    List<User> findByPreference(@Param("key") String key, @Param("value") String value);

    @Modifying

    @Query(value = "SELECT * FROM users WHERE " +
                   "(:name IS NULL OR LOWER(name) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
                   "(:email IS NULL OR LOWER(email) LIKE LOWER(CONCAT('%', :email, '%'))) AND " +
                   "(:role IS NULL OR role = CAST(:role AS text))",
           nativeQuery = true)
    List<User> searchUsers(@Param("name") String name,
                           @Param("email") String email,
                           @Param("role") String role);

    @Query(value = "SELECT * FROM users WHERE id IN :ids", nativeQuery = true)
    List<User> findAllByIds(@Param("ids") List<Long> ids);

    // ── Saga atomic counter UPDATEs (spec §8.2 + §16.11) ─────────────────────
    // COALESCE handles rows whose nullable counters have not been touched
    // since the column migration; GREATEST clamps the rollback at zero so a
    // stray void event can never produce a negative count.

    @Modifying
    @Query(value = "UPDATE users SET transactions_completed = " +
                   "COALESCE(transactions_completed, 0) + 1 " +
                   "WHERE id = :userId", nativeQuery = true)
    int incrementTransactionsCompleted(@Param("userId") Long userId);

    @Modifying
    @Query(value = "UPDATE users SET transactions_voided = " +
                   "COALESCE(transactions_voided, 0) + 1, " +
                   "transactions_completed = GREATEST(" +
                   "COALESCE(transactions_completed, 0) - 1, 0) " +
                   "WHERE id = :userId", nativeQuery = true)
    int compensateVoidedTransaction(@Param("userId") Long userId);

    @Modifying
    @Query(value = "UPDATE users SET transactions_voided = " +
                   "COALESCE(transactions_voided, 0) + 1 " +
                   "WHERE id = :userId", nativeQuery = true)
    int incrementTransactionsVoided(@Param("userId") Long userId);
}
