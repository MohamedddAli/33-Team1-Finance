package com.team33.financetracker.user.messaging.repository;

import com.team33.financetracker.user.messaging.model.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, Long> {

    boolean existsByRoutingKeyAndEventId(String routingKey, String eventId);
}
