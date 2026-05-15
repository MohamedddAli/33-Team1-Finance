package com.team33.financetracker.account.repository;

import com.team33.financetracker.account.model.Account;
import com.team33.financetracker.account.model.AccountStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    // S2-F1
    List<Account> findByStatusAndBalanceBetweenOrderByBalanceDesc(
        AccountStatus status, Double minBalance, Double maxBalance);

    // S2-F3
    @Query(value = """
        SELECT
            COALESCE(SUM(CASE WHEN t.type = 'INCOME' THEN t.amount ELSE 0 END), 0),
            COALESCE(SUM(CASE WHEN t.type = 'EXPENSE' THEN t.amount ELSE 0 END), 0),
            COUNT(t.id)
        FROM transactions t
        WHERE t.account_id = :accountId
          AND t.status = 'COMPLETED'
          AND CAST(t.transaction_date AS date) BETWEEN :startDate AND :endDate
        """, nativeQuery = true)
    Object[] getTransactionSummary(
        @Param("accountId") Long accountId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    // S2-F4
    @Query(value = """
        SELECT COUNT(*) FROM transactions
        WHERE account_id = :accountId
          AND status = 'PENDING'
        """, nativeQuery = true)
    Long countPendingTransactions(@Param("accountId") Long accountId);

    // S2-F5
    @Query(value = """
        SELECT * FROM accounts
        WHERE account_details ->> :key = :value
        AND (:status IS NULL OR status = :status)
        """, nativeQuery = true)
    List<Account> findByDetailField(
        @Param("key") String key,
        @Param("value") String value,
        @Param("status") String status
    );

    // S2-F6
    @Query(nativeQuery = true, value = "SELECT id, name, balance FROM accounts ORDER BY balance DESC LIMIT :limit")
    List<Object[]> findTopBalanceAccounts(int limit);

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

    // S2-F9
    @Query(value = """
        SELECT DISTINCT a.* FROM accounts a
        JOIN account_statements s ON s.account_id = a.id
        WHERE s.expiry_date < CURRENT_DATE
        """, nativeQuery = true)
    List<Account> findAccountsWithExpiredStatements();

    @Query("SELECT a FROM Account a WHERE LOWER(a.name) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Account> searchAccounts(@Param("keyword") String keyword);

    // S2-F3 lookup: balance summary
    @Query("SELECT a FROM Account a WHERE a.userId = :userId AND a.status = com.team33.financetracker.account.model.AccountStatus.ACTIVE")
    List<Account> findActiveAccountsByUserId(@Param("userId") Long userId);

    // S2-F12
    @Query(value = """
        SELECT COUNT(t.id) AS total_orders, COALESCE(SUM(t.amount), 0.0) AS total_revenue
        FROM transactions t
        WHERE t.account_id = :accountId
        """, nativeQuery = true)
    List<Object[]> getAccountDashboardStats(@Param("accountId") Long accountId);

    long countByStatus(String status);
}
