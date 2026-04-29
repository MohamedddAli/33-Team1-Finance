package com.team33.financetracker.budget.repository.cassandra;

import com.team33.financetracker.budget.model.cassandra.BudgetUsageEvent;
import com.team33.financetracker.budget.model.cassandra.BudgetUsageEventKey;
import java.util.List;
import org.springframework.data.cassandra.repository.CassandraRepository;
import org.springframework.data.cassandra.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface BudgetUsageEventRepository extends CassandraRepository<BudgetUsageEvent, BudgetUsageEventKey> {

    @Query("SELECT * FROM budget_usage_events WHERE budget_id = ?0 ORDER BY timestamp DESC")
    List<BudgetUsageEvent> findByBudgetId(Long budgetId);
}
