package com.team33.financetracker.transaction.repository;

import com.team33.financetracker.transaction.model.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, Long> {

    boolean existsByRoutingKeyAndEventId(String routingKey, String eventId);
}
