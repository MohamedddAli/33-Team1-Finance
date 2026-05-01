package com.team33.financetracker.user.event;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Common MongoEvent Interface
 */
public interface MongoEvent {
    /**
     * @return MongoDB ObjectId
     */
    String getId();

    /**
     * @return When the event occurred
     */
    LocalDateTime getTimestamp();

    /**
     * @return MongoEvent action (e.g., REGISTERED)
     */
    String getAction();

    /**
     * @return Additional event context
     */
    Map<String, Object> getDetails();
}
